import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import {
  DispositivoRequest,
  DispositivoResponse,
  DispositivoUpdateRequest,
  EstadoDispositivo,
  UmbralRequest,
} from '../../shared/models/dispositivo.model';
import { DeviceFilters, DeviceService } from './device.service';

interface DeviceState {
  dispositivos: DispositivoResponse[];
  selectedId: string | null;
  loading: boolean;
  error: string | null;
}

const initialState: DeviceState = {
  dispositivos: [],
  selectedId: null,
  loading: false,
  error: null,
};

export const DeviceStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ dispositivos, selectedId }) => ({
    selectedDevice: computed(() => dispositivos().find((d) => d.id === selectedId()) ?? null),
    activos: computed(() => dispositivos().filter((d) => d.estado === 'ACTIVO').length),
    enFallo: computed(() => dispositivos().filter((d) => d.estado === 'FALLO').length),
  })),
  withMethods((store, deviceService = inject(DeviceService)) => ({
    async loadAll(filters: DeviceFilters = {}) {
      patchState(store, { loading: true, error: null });
      try {
        const dispositivos = await firstValueFrom(deviceService.list(filters));
        patchState(store, { dispositivos, loading: false });
      } catch {
        patchState(store, { loading: false, error: 'No se pudieron cargar los dispositivos' });
      }
    },

    async loadByParcela(parcelaId: string) {
      patchState(store, { loading: true, error: null });
      try {
        const dispositivos = await firstValueFrom(deviceService.listByParcela(parcelaId));
        patchState(store, { dispositivos, loading: false });
      } catch {
        patchState(store, { loading: false, error: 'No se pudieron cargar los dispositivos' });
      }
    },

    select(deviceId: string | null) {
      patchState(store, { selectedId: deviceId });
    },

    async create(payload: DispositivoRequest) {
      const dispositivo = await firstValueFrom(deviceService.create(payload));
      patchState(store, { dispositivos: [...store.dispositivos(), dispositivo] });
      return dispositivo;
    },

    async update(deviceId: string, payload: DispositivoUpdateRequest) {
      const dispositivo = await firstValueFrom(deviceService.update(deviceId, payload));
      patchState(store, {
        dispositivos: store.dispositivos().map((d) => (d.id === deviceId ? dispositivo : d)),
      });
      return dispositivo;
    },

    async updateEstado(deviceId: string, estado: EstadoDispositivo) {
      const dispositivo = await firstValueFrom(deviceService.updateEstado(deviceId, estado));
      patchState(store, {
        dispositivos: store.dispositivos().map((d) => (d.id === deviceId ? dispositivo : d)),
      });
      return dispositivo;
    },

    async updateUmbrales(deviceId: string, payload: UmbralRequest) {
      const dispositivo = await firstValueFrom(deviceService.updateUmbrales(deviceId, payload));
      patchState(store, {
        dispositivos: store.dispositivos().map((d) => (d.id === deviceId ? dispositivo : d)),
      });
      return dispositivo;
    },

    async remove(deviceId: string) {
      await firstValueFrom(deviceService.delete(deviceId));
      patchState(store, { dispositivos: store.dispositivos().filter((d) => d.id !== deviceId) });
    },
  })),
);
