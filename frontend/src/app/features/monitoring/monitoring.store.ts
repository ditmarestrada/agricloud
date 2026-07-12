import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { DispositivoResponse } from '../../shared/models/dispositivo.model';
import { FincaResponse } from '../../shared/models/finca.model';
import { ParcelaResponse } from '../../shared/models/parcela.model';
import { FarmService } from '../farms/farm.service';
import { ParcelService } from '../parcels/parcel.service';
import { DeviceService } from '../devices/device.service';

interface MonitoringState {
  fincaId: string | null;
  finca: FincaResponse | null;
  parcelas: ParcelaResponse[];
  dispositivos: DispositivoResponse[];
  loading: boolean;
  error: string | null;
}

const initialState: MonitoringState = {
  fincaId: null,
  finca: null,
  parcelas: [],
  dispositivos: [],
  loading: false,
  error: null,
};

export const MonitoringStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ dispositivos }) => ({
    activos: computed(() => dispositivos().filter((d) => d.estado === 'ACTIVO').length),
    enFallo: computed(() => dispositivos().filter((d) => d.estado === 'FALLO').length),
  })),
  withMethods(
    (
      store,
      farmService = inject(FarmService),
      parcelService = inject(ParcelService),
      deviceService = inject(DeviceService),
    ) => ({
      async loadFinca(fincaId: string) {
        patchState(store, { ...initialState, loading: true, fincaId });
        try {
          const [finca, parcelas, dispositivos] = await Promise.all([
            firstValueFrom(farmService.getById(fincaId)),
            firstValueFrom(parcelService.list(fincaId)),
            firstValueFrom(deviceService.list({ fincaId })),
          ]);
          patchState(store, { finca, parcelas, dispositivos, loading: false });
        } catch {
          patchState(store, { loading: false, error: 'No se pudo cargar la finca' });
        }
      },

      /** Vuelve a traer solo los dispositivos — usado tras una alerta en vivo para refrescar estados */
      async refreshDispositivos() {
        const fincaId = store.fincaId();
        if (!fincaId) return;
        const dispositivos = await firstValueFrom(deviceService.list({ fincaId }));
        patchState(store, { dispositivos });
      },
    }),
  ),
);
