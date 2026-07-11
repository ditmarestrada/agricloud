import { Routes } from '@angular/router';

export const DEVICES_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./device-list').then((m) => m.DeviceList),
  },
  {
    path: ':deviceId',
    loadComponent: () => import('./device-detail').then((m) => m.DeviceDetail),
  },
];
