import { Routes } from '@angular/router';

export const FARMS_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./farm-list').then((m) => m.FarmList),
  },
  {
    path: 'new',
    loadComponent: () => import('./farm-form').then((m) => m.FarmForm),
  },
  {
    path: ':fincaId/edit',
    loadComponent: () => import('./farm-form').then((m) => m.FarmForm),
  },
  {
    path: ':fincaId/parcels',
    loadChildren: () => import('../parcels/parcels.routes').then((m) => m.PARCELS_ROUTES),
  },
  {
    path: ':fincaId',
    loadComponent: () => import('./farm-detail').then((m) => m.FarmDetail),
  },
];
