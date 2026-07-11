import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { FincaRequest, FincaResponse } from '../../shared/models/finca.model';
import { FarmService } from './farm.service';

interface FarmState {
  fincas: FincaResponse[];
  selectedId: string | null;
  loading: boolean;
  error: string | null;
}

const initialState: FarmState = {
  fincas: [],
  selectedId: null,
  loading: false,
  error: null,
};

export const FarmStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ fincas, selectedId }) => ({
    selectedFinca: computed(() => fincas().find((f) => f.id === selectedId()) ?? null),
  })),
  withMethods((store, farmService = inject(FarmService)) => ({
    async loadAll() {
      patchState(store, { loading: true, error: null });
      try {
        const fincas = await firstValueFrom(farmService.list());
        patchState(store, { fincas, loading: false });
      } catch {
        patchState(store, { loading: false, error: 'No se pudieron cargar las fincas' });
      }
    },

    select(fincaId: string | null) {
      patchState(store, { selectedId: fincaId });
    },

    async create(payload: FincaRequest) {
      const finca = await firstValueFrom(farmService.create(payload));
      patchState(store, { fincas: [...store.fincas(), finca] });
      return finca;
    },

    async update(fincaId: string, payload: FincaRequest) {
      const finca = await firstValueFrom(farmService.update(fincaId, payload));
      patchState(store, {
        fincas: store.fincas().map((f) => (f.id === fincaId ? finca : f)),
      });
      return finca;
    },

    async remove(fincaId: string) {
      await firstValueFrom(farmService.delete(fincaId));
      patchState(store, { fincas: store.fincas().filter((f) => f.id !== fincaId) });
    },
  })),
);
