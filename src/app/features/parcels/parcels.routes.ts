import { Routes } from '@angular/router';

export const PARCELS_ROUTES: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./parcel-form').then((m) => m.ParcelForm),
  },
  {
    path: ':parcelaId/edit',
    loadComponent: () => import('./parcel-form').then((m) => m.ParcelForm),
  },
  {
    path: ':parcelaId/devices/new',
    loadComponent: () => import('../devices/device-form').then((m) => m.DeviceForm),
  },
  {
    path: ':parcelaId',
    loadComponent: () => import('./parcel-detail').then((m) => m.ParcelDetail),
  },
];
