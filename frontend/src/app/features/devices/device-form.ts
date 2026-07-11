import { Component, computed, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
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
  imports: [ReactiveFormsModule, RouterLink, MapPointEditor],
  templateUrl: './device-form.html',
})
export class DeviceForm {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly parcelStore = inject(ParcelStore);
  readonly deviceStore = inject(DeviceStore);

  readonly fincaId = signal(this.route.snapshot.paramMap.get('fincaId')!);
  readonly parcelaId = signal(this.route.snapshot.paramMap.get('parcelaId')!);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly coordenadas = signal<GeoJsonPoint | undefined>(undefined);

  readonly parcelaPoligono = computed(
    () => this.parcelStore.parcelas().find((p) => p.id === this.parcelaId())?.poligono,
  );

  readonly subtipoLabels = SUBTIPO_LABELS;
  readonly tipos: TipoDispositivo[] = ['SENSOR', 'ACTUADOR'];

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    tipo: ['SENSOR' as TipoDispositivo, Validators.required],
    subtipo: ['HUMEDAD_SUELO' as SubtipoDispositivo, Validators.required],
    descripcion: [''],
    umbralMinimo: [null as number | null],
    umbralMaximo: [null as number | null],
  });

  /** Subtipos válidos para el tipo actualmente seleccionado */
  readonly subtiposDisponibles = computed(() => SUBTIPOS_POR_TIPO[this.tipoActual()]);

  /** Signal derivada del valor reactivo del form, para poder usarla en el template */
  private readonly tipoActual = signal<TipoDispositivo>('SENSOR');

  constructor() {
    if (this.parcelStore.parcelas().length === 0) {
      this.parcelStore.loadByFinca(this.fincaId());
    }

    this.form.controls.tipo.valueChanges.subscribe((tipo) => {
      this.tipoActual.set(tipo);
      // si el subtipo actual ya no es válido para el nuevo tipo, resetea al primero disponible
      const disponibles = SUBTIPOS_POR_TIPO[tipo];
      if (!disponibles.includes(this.form.controls.subtipo.value)) {
        this.form.controls.subtipo.setValue(disponibles[0]);
      }
      // los umbrales no aplican a ACTUADOR — limpiar para no enviar datos que el backend va a ignorar
      if (tipo === 'ACTUADOR') {
        this.form.patchValue({ umbralMinimo: null, umbralMaximo: null });
      }
    });
  }

  async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    const value = this.form.getRawValue();

    try {
      await this.deviceStore.create({
        fincaId: this.fincaId(),
        parcelaId: this.parcelaId(),
        nombre: value.nombre,
        tipo: value.tipo,
        subtipo: value.subtipo,
        descripcion: value.descripcion || undefined,
        coordenadas: this.coordenadas(),
        umbralMinimo: value.umbralMinimo ?? undefined,
        umbralMaximo: value.umbralMaximo ?? undefined,
      });
      this.router.navigate(['/farms', this.fincaId(), 'parcels', this.parcelaId()]);
    } catch {
      this.error.set('No se pudo crear el dispositivo');
    } finally {
      this.saving.set(false);
    }
  }
}
