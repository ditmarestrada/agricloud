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

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
    umbralMinimo: [null as number | null],
    umbralMaximo: [null as number | null],
  });

  /** true si el dispositivo (nuevo o existente) es de tipo SENSOR — solo entonces aplican umbrales */
  readonly esSensor = computed(() => {
    const id = this.deviceId();
    if (!id) return this.tipoCreacion() === 'SENSOR';
    return this.deviceStore.dispositivos().find((d) => d.id === id)?.tipo === 'SENSOR';
  });

  async ngOnInit(): Promise<void> {
    const deviceId = this.route.snapshot.paramMap.get('deviceId');

    if (deviceId) {
      // ---- Modo edición ----
      this.deviceId.set(deviceId);
      if (this.deviceStore.dispositivos().length === 0) {
        await this.deviceStore.loadAll();
      }
      const d = this.deviceStore.dispositivos().find((x) => x.id === deviceId);
      if (!d) return;

      this.fincaId.set(d.fincaId);
      this.parcelaId.set(d.parcelaId);
      this.form.patchValue({
        nombre: d.nombre,
        descripcion: d.descripcion ?? '',
        umbralMinimo: d.umbralMinimo ?? null,
        umbralMaximo: d.umbralMaximo ?? null,
      });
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
      this.form.patchValue({ umbralMinimo: null, umbralMaximo: null });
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

    try {
      if (id) {
        await this.deviceStore.update(id, {
          nombre: value.nombre,
          descripcion: value.descripcion || undefined,
          coordenadas: this.coordenadas(),
          umbralMinimo: value.umbralMinimo ?? undefined,
          umbralMaximo: value.umbralMaximo ?? undefined,
        });
      } else {
        await this.deviceStore.create({
          fincaId: this.fincaId(),
          parcelaId: this.parcelaId(),
          nombre: value.nombre,
          tipo: this.tipoCreacion(),
          subtipo: this.subtipoCreacion(),
          descripcion: value.descripcion || undefined,
          coordenadas: this.coordenadas(),
          umbralMinimo: value.umbralMinimo ?? undefined,
          umbralMaximo: value.umbralMaximo ?? undefined,
        });
      }
      this.router.navigate(['/farms', this.fincaId(), 'parcels', this.parcelaId()]);
    } catch {
      this.error.set('No se pudo guardar el dispositivo');
    } finally {
      this.saving.set(false);
    }
  }
}
