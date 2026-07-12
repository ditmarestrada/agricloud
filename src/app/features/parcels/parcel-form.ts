import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import booleanContains from '@turf/boolean-contains';
import { polygon as turfPolygon } from '@turf/helpers';
import { MapPolygonEditor } from '../../shared/ui/map-polygon-editor';
import { GeoJsonPolygon } from '../../shared/models/geo.model';
import { FarmStore } from '../farms/farm.store';
import { ParcelStore } from './parcel.store';

@Component({
  selector: 'app-parcel-form',
  imports: [ReactiveFormsModule, RouterLink, MapPolygonEditor],
  templateUrl: './parcel-form.html',
})
export class ParcelForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly farmStore = inject(FarmStore);
  readonly parcelStore = inject(ParcelStore);

  readonly fincaId = signal<string>('');
  readonly parcelaId = signal<string | null>(null);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly poligono = signal<GeoJsonPolygon | undefined>(undefined);

  readonly fincaPoligono = computed(
    () => this.farmStore.fincas().find((f) => f.id === this.fincaId())?.poligono,
  );

  /** Finca + parcelas hermanas (excluyendo la que se está editando) como capas no editables */
  readonly referencePolygons = computed(() => {
    const refs = [];
    const finca = this.fincaPoligono();
    if (finca) refs.push(finca);

    const hermanas = this.parcelStore
      .parcelas()
      .filter((p) => p.id !== this.parcelaId())
      .map((p) => p.poligono)
      .filter((p): p is NonNullable<typeof p> => !!p);

    return [...refs, ...hermanas];
  });

  /** Advertencia visual, no bloqueante — la garantía real requeriría validación en backend (PostGIS) */
  readonly fueraDeFinca = computed(() => {
    const parcela = this.poligono();
    const finca = this.fincaPoligono();
    if (!parcela || !finca) return false;
    try {
      return !booleanContains(turfPolygon(finca.coordinates), turfPolygon(parcela.coordinates));
    } catch {
      return false; // geometría inválida a medio dibujar, no molestar con el aviso todavía
    }
  });

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    tipoCultivo: [''],
  });

  async ngOnInit(): Promise<void> {
    // fincaId siempre viene del padre (/farms/:fincaId/parcels/...)
    const fincaId = this.route.snapshot.paramMap.get('fincaId')!;
    this.fincaId.set(fincaId);

    if (this.farmStore.fincas().length === 0) {
      await this.farmStore.loadAll();
    }
    if (this.parcelStore.parcelas().length === 0) {
      await this.parcelStore.loadByFinca(fincaId);
    }

    const parcelaId = this.route.snapshot.paramMap.get('parcelaId');
    if (!parcelaId) return;

    this.parcelaId.set(parcelaId);

    const parcela = this.parcelStore.parcelas().find((p) => p.id === parcelaId);
    if (parcela) {
      this.form.patchValue({
        nombre: parcela.nombre,
        tipoCultivo: parcela.tipoCultivo ?? '',
      });
      this.poligono.set(parcela.poligono);
    }
  }

  async submit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    const payload = { ...this.form.getRawValue(), poligono: this.poligono() };
    const fincaId = this.fincaId();

    try {
      const id = this.parcelaId();
      const parcela = id
        ? await this.parcelStore.update(fincaId, id, payload)
        : await this.parcelStore.create(fincaId, payload);
      this.router.navigate(['/farms', fincaId, 'parcels', parcela.id]);
    } catch {
      this.error.set('No se pudo guardar la parcela');
    } finally {
      this.saving.set(false);
    }
  }
}
