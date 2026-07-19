import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormsModule, FormBuilder, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MapPointEditor } from '../../shared/ui/map-point-editor';
import { GeoJsonPoint } from '../../shared/models/geo.model';
import {
  SubtipoDispositivo,
  SUBTIPO_LABELS,
  TipoDispositivo,
} from '../../shared/models/dispositivo.model';
import { ParcelStore } from '../parcels/parcel.store';
import { DeviceStore } from './device.store';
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
  private readonly toastService = inject(ToastService);
  readonly parcelStore = inject(ParcelStore);
  readonly deviceStore = inject(DeviceStore);

  readonly fincaId = signal<string>('');
  readonly parcelaId = signal<string>('');
  readonly deviceId = signal<string | null>(null); // null = modo creación
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly coordenadas = signal<GeoJsonPoint | undefined>(undefined);

  /** Umbral actual del dispositivo (modo edición) — se reenvía tal cual en el PUT
   *  para no perderlo, ya que este formulario no lo edita (eso es en device-detail) */
  private readonly umbralMinimoActual = signal<number | undefined>(undefined);
  private readonly umbralMaximoActual = signal<number | undefined>(undefined);

  /** Solo aplica en modo edición: de dónde venía device-detail, para devolverle el mismo origen */
  private readonly returnFrom = signal<string | null>(null);
  private readonly returnFincaId = signal<string | null>(null);
  private readonly returnParcelaId = signal<string | null>(null);

  readonly editReturnQueryParams = computed(() =>
    this.returnFrom() === 'parcel'
      ? { from: 'parcel', fincaId: this.returnFincaId(), parcelaId: this.returnParcelaId() }
      : {},
  );

  /** En edición siempre se vuelve al detalle del dispositivo, nunca a la finca */
  readonly backLink = computed(() =>
    this.deviceId()
      ? ['/devices', this.deviceId()!]
      : ['/farms', this.fincaId(), 'parcels', this.parcelaId()],
  );

  readonly parcelaPoligono = computed(
    () => this.parcelStore.parcelas().find((p) => p.id === this.parcelaId())?.poligono,
  );

  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly tipos: TipoDispositivo[] = ['SENSOR', 'ACTUADOR'];

  // tipo/subtipo solo se usan en modo creación (no editables después)
  readonly tipoCreacion = signal<TipoDispositivo>('SENSOR');
  readonly subtipoCreacion = signal<SubtipoDispositivo>('HUMEDAD_SUELO');
  readonly subtiposDisponibles = computed(() => SUBTIPOS_POR_TIPO[this.tipoCreacion()]);

  // umbral — solo aplica en modo creación de un SENSOR (device-service)
  readonly umbralMinimo = signal<number | null>(null);
  readonly umbralMaximo = signal<number | null>(null);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
  });

  async ngOnInit(): Promise<void> {
    const deviceId = this.route.snapshot.paramMap.get('deviceId');

    if (deviceId) {
      // ---- Modo edición: nombre/descripcion/coordenadas (umbral se edita aparte, en device-detail) ----
      this.deviceId.set(deviceId);

      const qp = this.route.snapshot.queryParamMap;
      this.returnFrom.set(qp.get('from'));
      this.returnFincaId.set(qp.get('fincaId'));
      this.returnParcelaId.set(qp.get('parcelaId'));

      if (this.deviceStore.dispositivos().length === 0) {
        await this.deviceStore.loadAll();
      }
      const d = this.deviceStore.dispositivos().find((x) => x.id === deviceId);
      if (!d) return;

      this.fincaId.set(d.fincaId);
      this.parcelaId.set(d.parcelaId);
      this.form.patchValue({ nombre: d.nombre, descripcion: d.descripcion ?? '' });
      this.coordenadas.set(d.coordenadas);
      this.umbralMinimoActual.set(d.umbralMinimo);
      this.umbralMaximoActual.set(d.umbralMaximo);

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

    // ---- Modo edición: una sola llamada ----
    if (id) {
      try {
        await this.deviceStore.update(id, {
          nombre: value.nombre,
          descripcion: value.descripcion || undefined,
          coordenadas: this.coordenadas(),
          umbralMinimo: this.umbralMinimoActual(),
          umbralMaximo: this.umbralMaximoActual(),
        });
        this.toastService.success('Dispositivo actualizado');
        this.router.navigate(['/devices', id], { queryParams: this.editReturnQueryParams() });
      } catch (err) {
        this.error.set(extractErrorMessage(err, 'No se pudo guardar el dispositivo'));
      } finally {
        this.saving.set(false);
      }
      return;
    }

    // ---- Modo creación: 1) dispositivo (REGISTRADO) → 2) umbral si SENSOR (auto-activa a CONFIGURADO) ----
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

    // A partir de aquí el dispositivo YA EXISTE — si el paso 2 falla, no se
    // reintenta desde cero, se navega a su detalle para retomar desde ahí.
    const hayUmbral = this.umbralMinimo() != null || this.umbralMaximo() != null;

    if (this.tipoCreacion() === 'SENSOR' && hayUmbral) {
      try {
        // PATCH /umbrales auto-transiciona REGISTRADO → CONFIGURADO en el backend
        await this.deviceStore.updateUmbrales(dispositivoId, {
          umbralMinimo: this.umbralMinimo() ?? undefined,
          umbralMaximo: this.umbralMaximo() ?? undefined,
        });
        this.toastService.success('Dispositivo creado y configurado');
      } catch (err) {
        this.toastService.error(
          extractErrorMessage(err, 'El dispositivo se creó, pero no se pudo guardar el umbral.'),
        );
      }
    } else if (this.tipoCreacion() === 'ACTUADOR') {
      // los actuadores no tienen umbral — pasan a CONFIGURADO directo
      try {
        await this.deviceStore.updateEstado(dispositivoId, 'CONFIGURADO');
        this.toastService.success('Dispositivo creado y configurado');
      } catch (err) {
        this.toastService.error(
          extractErrorMessage(err, 'El dispositivo se creó, pero no se pudo activar. Actívalo desde su detalle.'),
        );
      }
    } else {
      // SENSOR sin umbral — se queda en REGISTRADO a propósito
      this.toastService.success('Dispositivo creado — configúralo desde su detalle para activarlo');
    }

    this.saving.set(false);
    this.router.navigate(['/devices', dispositivoId]);
  }
}
