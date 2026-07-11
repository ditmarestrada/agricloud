import { Component, OnInit, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MapPolygonEditor } from '../../shared/ui/map-polygon-editor';
import { GeoJsonPolygon } from '../../shared/models/geo.model';
import { FarmStore } from './farm.store';

@Component({
  selector: 'app-farm-form',
  imports: [ReactiveFormsModule, RouterLink, MapPolygonEditor],
  templateUrl: './farm-form.html',
})
export class FarmForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  readonly farmStore = inject(FarmStore);

  readonly fincaId = signal<string | null>(null);
  readonly saving = signal(false);
  readonly error = signal<string | null>(null);
  readonly poligono = signal<GeoJsonPolygon | undefined>(undefined);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
    ubicacion: [''],
  });

  async ngOnInit(): Promise<void> {
    const id = this.route.snapshot.paramMap.get('fincaId');
    if (!id) return;

    this.fincaId.set(id);

    if (this.farmStore.fincas().length === 0) {
      await this.farmStore.loadAll();
    }

    const finca = this.farmStore.fincas().find((f) => f.id === id);
    if (finca) {
      this.form.patchValue({
        nombre: finca.nombre,
        descripcion: finca.descripcion ?? '',
        ubicacion: finca.ubicacion ?? '',
      });
      this.poligono.set(finca.poligono);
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

    try {
      const id = this.fincaId();
      const finca = id
        ? await this.farmStore.update(id, payload)
        : await this.farmStore.create(payload);
      this.router.navigate(['/farms', finca.id]);
    } catch {
      this.error.set('No se pudo guardar la finca');
    } finally {
      this.saving.set(false);
    }
  }
}
