import { Routes } from '@angular/router';

export const MONITORING_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./monitoring-select').then((m) => m.MonitoringSelect),
  },
  {
    path: ':fincaId',
    loadComponent: () => import('./monitoring-live').then((m) => m.MonitoringLive),
  },
  {
    path: ':fincaId/parcels/:parcelaId',
    loadComponent: () => import('./parcel-dashboard').then((m) => m.ParcelDashboard),
  },
];
