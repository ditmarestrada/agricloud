import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { ParcelaRequest, ParcelaResponse } from '../../shared/models/parcela.model';
import { ParcelService } from './parcel.service';

interface ParcelState {
  fincaId: string | null;
  parcelas: ParcelaResponse[];
  selectedId: string | null;
  loading: boolean;
  error: string | null;
}

const initialState: ParcelState = {
  fincaId: null,
  parcelas: [],
  selectedId: null,
  loading: false,
  error: null,
};

export const ParcelStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ parcelas, selectedId }) => ({
    selectedParcela: computed(() => parcelas().find((p) => p.id === selectedId()) ?? null),
  })),
  withMethods((store, parcelService = inject(ParcelService)) => ({
    async loadByFinca(fincaId: string) {
      patchState(store, { loading: true, error: null, fincaId });
      try {
        const parcelas = await firstValueFrom(parcelService.list(fincaId));
        patchState(store, { parcelas, loading: false });
      } catch {
        patchState(store, { loading: false, error: 'No se pudieron cargar las parcelas' });
      }
    },

    select(parcelaId: string | null) {
      patchState(store, { selectedId: parcelaId });
    },

    async create(fincaId: string, payload: ParcelaRequest) {
      const parcela = await firstValueFrom(parcelService.create(fincaId, payload));
      patchState(store, { parcelas: [...store.parcelas(), parcela] });
      return parcela;
    },

    async update(fincaId: string, parcelaId: string, payload: ParcelaRequest) {
      const parcela = await firstValueFrom(parcelService.update(fincaId, parcelaId, payload));
      patchState(store, {
        parcelas: store.parcelas().map((p) => (p.id === parcelaId ? parcela : p)),
      });
      return parcela;
    },

    async remove(fincaId: string, parcelaId: string) {
      await firstValueFrom(parcelService.delete(fincaId, parcelaId));
      patchState(store, { parcelas: store.parcelas().filter((p) => p.id !== parcelaId) });
    },
  })),
);
