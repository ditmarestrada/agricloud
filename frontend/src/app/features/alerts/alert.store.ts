import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { AlertResponse, EstadoAlerta, Severidad } from '../../shared/models/alerta.model';
import { AlertService } from '../../core/alerts/alert.service';

const PAGE_SIZE = 20;

interface AlertListFilters {
  fincaId: string | null;
  parcelaId: string | null;
  severidad: Severidad | null;
  estado: EstadoAlerta | null;
}

interface AlertState {
  alerts: AlertResponse[];
  page: number;
  totalPages: number;
  totalElements: number;
  loading: boolean;
  error: string | null;
  filters: AlertListFilters;
}

const initialState: AlertState = {
  alerts: [],
  page: 0,
  totalPages: 0,
  totalElements: 0,
  loading: false,
  error: null,
  filters: { fincaId: null, parcelaId: null, severidad: null, estado: null },
};

export const AlertStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withMethods((store, alertService = inject(AlertService)) => {
    const loadPage = async (page: number): Promise<void> => {
      patchState(store, { loading: true, error: null });
      const f = store.filters();
      try {
        const result = await firstValueFrom(
          alertService.list({
            fincaId: f.fincaId ?? undefined,
            parcelaId: f.parcelaId ?? undefined,
            severidad: f.severidad ?? undefined,
            estado: f.estado ?? undefined,
            page,
            size: PAGE_SIZE,
          }),
        );
        patchState(store, {
          alerts: result.content,
          page: result.number,
          totalPages: result.totalPages,
          totalElements: result.totalElements,
          loading: false,
        });
      } catch {
        patchState(store, { loading: false, error: 'No se pudieron cargar las alertas' });
      }
    };

    return {
      loadPage,

      setFincaFilter(fincaId: string | null) {
        patchState(store, { filters: { ...store.filters(), fincaId, parcelaId: null } });
        loadPage(0);
      },

      setParcelaFilter(parcelaId: string | null) {
        patchState(store, { filters: { ...store.filters(), parcelaId } });
        loadPage(0);
      },

      setSeveridadFilter(severidad: Severidad | null) {
        patchState(store, { filters: { ...store.filters(), severidad } });
        loadPage(0);
      },

      setEstadoFilter(estado: EstadoAlerta | null) {
        patchState(store, { filters: { ...store.filters(), estado } });
        loadPage(0);
      },

      async resolve(id: string) {
        const updated = await firstValueFrom(alertService.resolve(id));
        patchState(store, { alerts: store.alerts().map((a) => (a.id === id ? updated : a)) });
        return updated;
      },

      async ignore(id: string) {
        const updated = await firstValueFrom(alertService.ignore(id));
        patchState(store, { alerts: store.alerts().map((a) => (a.id === id ? updated : a)) });
        return updated;
      },

      /**
       * Antepone una alerta recién llegada por WebSocket. Solo se muestra si:
       * - estamos viendo la página 0 (la más reciente)
       * - coincide con los filtros activos (finca/parcela/severidad/estado)
       * - no está ya en la lista (evita duplicados si el fetch de detalle tarda)
       */
      prependLive(alert: AlertResponse) {
        const f = store.filters();
        if (store.page() !== 0) return;
        if (f.fincaId && alert.fincaId !== f.fincaId) return;
        if (f.parcelaId && alert.parcelaId !== f.parcelaId) return;
        if (f.severidad && alert.severidad !== f.severidad) return;
        if (f.estado && alert.estado !== f.estado) return;
        if (store.alerts().some((a) => a.id === alert.id)) return;

        patchState(store, {
          alerts: [alert, ...store.alerts()].slice(0, PAGE_SIZE),
          totalElements: store.totalElements() + 1,
        });
      },
    };
  }),
);
