import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ReactiveFormsModule, FormsModule, FormBuilder, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { MapPointEditor } from '../../shared/ui/map-point-editor';
import { GeoJsonPoint } from '../../shared/models/geo.model';
import { TipoSensor } from '../../shared/models/alert-threshold.model';
import {
  SubtipoDispositivo,
  SUBTIPO_LABELS,
  TipoDispositivo,
} from '../../shared/models/dispositivo.model';
import { ParcelStore } from '../parcels/parcel.store';
import { DeviceStore } from './device.store';
import { AlertThresholdService } from './alert-threshold.service';
import { ToastService } from '../../core/layout/toast.service';
import { extractErrorMessage } from '../../core/api/http-error.util';

/** Espejo de SUBTIPOS_SENSOR/SUBTIPOS_ACTUADOR en DeviceService (backend) */
const SUBTIPOS_POR_TIPO: Record<TipoDispositivo, SubtipoDispositivo[]> = {
  SENSOR: ['HUMEDAD_SUELO', 'TEMPERATURA', 'HUMEDAD_AIRE', 'LLUVIA'],
  ACTUADOR: ['VALVULA', 'BOMBA'],
};

@Component({
  selector: 'app-device-form',
  imports: [ReactiveFormsModule, FormsModule, RouterLink, MapPointEditor],
  templateUrl: './device-form.html',
})
export class DeviceForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly alertThresholdService = inject(AlertThresholdService);
  private readonly toastService = inject(ToastService);
  readonly parcelStore = inject(ParcelStore);
  readonly deviceStore = inject(DeviceStore);

  readonly fincaId = signal<string>('');
  readonly parcelaId = signal<string>('');
  readonly deviceId = signal<string | null>(null); // null = modo creación
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly coordenadas = signal<GeoJsonPoint | undefined>(undefined);

  readonly parcelaPoligono = computed(
    () => this.parcelStore.parcelas().find((p) => p.id === this.parcelaId())?.poligono,
  );

  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly tipos: TipoDispositivo[] = ['SENSOR', 'ACTUADOR'];

  // tipo/subtipo solo se usan en modo creación (no editables después, según DispositivoUpdateRequest)
  readonly tipoCreacion = signal<TipoDispositivo>('SENSOR');
  readonly subtipoCreacion = signal<SubtipoDispositivo>('HUMEDAD_SUELO');
  readonly subtiposDisponibles = computed(() => SUBTIPOS_POR_TIPO[this.tipoCreacion()]);

  // umbral — solo aplica en modo creación de un SENSOR (alert-service, ya no device-service)
  readonly umbralMinimo = signal<number | null>(null);
  readonly umbralMaximo = signal<number | null>(null);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
  });

  async ngOnInit(): Promise<void> {
    const deviceId = this.route.snapshot.paramMap.get('deviceId');

    if (deviceId) {
      // ---- Modo edición: solo nombre/descripcion/coordenadas (tipo/subtipo/umbral fuera) ----
      this.deviceId.set(deviceId);
      if (this.deviceStore.dispositivos().length === 0) {
        await this.deviceStore.loadAll();
      }
      const d = this.deviceStore.dispositivos().find((x) => x.id === deviceId);
      if (!d) return;

      this.fincaId.set(d.fincaId);
      this.parcelaId.set(d.parcelaId);
      this.form.patchValue({ nombre: d.nombre, descripcion: d.descripcion ?? '' });
      this.coordenadas.set(d.coordenadas);

      if (this.parcelStore.parcelas().length === 0) {
        await this.parcelStore.loadByFinca(d.fincaId);
      }
      return;
    }

    // ---- Modo creación (rutas anidadas bajo /farms/:fincaId/parcels/:parcelaId) ----
    this.fincaId.set(this.route.snapshot.paramMap.get('fincaId')!);
    this.parcelaId.set(this.route.snapshot.paramMap.get('parcelaId')!);
    if (this.parcelStore.parcelas().length === 0) {
      await this.parcelStore.loadByFinca(this.fincaId());
    }
  }

  onTipoChange(tipo: TipoDispositivo): void {
    this.tipoCreacion.set(tipo);
    const disponibles = SUBTIPOS_POR_TIPO[tipo];
    if (!disponibles.includes(this.subtipoCreacion())) {
      this.subtipoCreacion.set(disponibles[0]);
    }
    if (tipo === 'ACTUADOR') {
      this.umbralMinimo.set(null);
      this.umbralMaximo.set(null);
    }
  }

  async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    const value = this.form.getRawValue();
    const id = this.deviceId();

    // ---- Modo edición: una sola llamada, sin orquestación ----
    if (id) {
      try {
        await this.deviceStore.update(id, {
          nombre: value.nombre,
          descripcion: value.descripcion || undefined,
          coordenadas: this.coordenadas(),
        });
        this.toastService.success('Dispositivo actualizado');
        this.router.navigate(['/devices', id]);
      } catch (err) {
        this.error.set(extractErrorMessage(err, 'No se pudo guardar el dispositivo'));
      } finally {
        this.saving.set(false);
      }
      return;
    }

    // ---- Modo creación: 1) dispositivo → 2) umbral (si SENSOR y con valores) → 3) estado CONFIGURADO ----
    let dispositivoId: string;
    try {
      const dispositivo = await this.deviceStore.create({
        fincaId: this.fincaId(),
        parcelaId: this.parcelaId(),
        nombre: value.nombre,
        tipo: this.tipoCreacion(),
        subtipo: this.subtipoCreacion(),
        descripcion: value.descripcion || undefined,
        coordenadas: this.coordenadas(),
      });
      dispositivoId = dispositivo.id;
    } catch (err) {
      // paso 1 falló — nada se creó, error normal en el formulario
      this.error.set(extractErrorMessage(err, 'No se pudo crear el dispositivo'));
      this.saving.set(false);
      return;
    }

    // A partir de aquí el dispositivo YA EXISTE — si algo falla, no se reintenta
    // desde cero, se navega a su detalle para que el usuario retome desde ahí.
    const hayUmbral = this.umbralMinimo() != null || this.umbralMaximo() != null;

    if (this.tipoCreacion() === 'SENSOR' && hayUmbral) {
      try {
        await firstValueFrom(
          this.alertThresholdService.createOrUpdate({
            deviceId: dispositivoId,
            tipoSensor: this.subtipoCreacion() as TipoSensor,
            valorMinimo: this.umbralMinimo() ?? undefined,
            valorMaximo: this.umbralMaximo() ?? undefined,
          }),
        );
      } catch (err) {
        if (err instanceof HttpErrorResponse && err.status === 503) {
          this.toastService.error(
            'El dispositivo se creó, pero el servicio de umbrales no responde ahora mismo. Configúralo de nuevo en unos minutos desde su detalle.',
          );
        } else {
          this.toastService.error(extractErrorMessage(err, 'El dispositivo se creó, pero no se pudo guardar el umbral.'));
        }
        this.saving.set(false);
        this.router.navigate(['/devices', dispositivoId]);
        return;
      }
    }

    // Paso 3: pasar a CONFIGURADO — solo si es ACTUADOR (nunca necesita umbral) o
    // si es SENSOR y de verdad se configuró un umbral (si no, se queda en REGISTRADO
    // a propósito, coherente con lo que documenta el propio enum de estados).
    const debeConfigurarse = this.tipoCreacion() === 'ACTUADOR' || hayUmbral;
    if (debeConfigurarse) {
      try {
        await this.deviceStore.updateEstado(dispositivoId, 'CONFIGURADO');
        this.toastService.success('Dispositivo creado y configurado');
      } catch (err) {
        this.toastService.error(
          extractErrorMessage(
            err,
            'El dispositivo se creó, pero no se pudo activar. Actívalo desde su detalle.',
          ),
        );
      }
    } else {
      this.toastService.success('Dispositivo creado — configúralo desde su detalle para activarlo');
    }

    this.saving.set(false);
    this.router.navigate(['/devices', dispositivoId]);
  }
}
