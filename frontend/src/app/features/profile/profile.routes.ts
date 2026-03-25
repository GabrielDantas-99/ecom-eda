import { Routes } from '@angular/router';

export const PROFILE_ROUTES: Routes = [
  {
    path: 'orders',
    loadComponent: () =>
      import('./pages/order-history/order-history.component')
        .then(m => m.OrderHistoryComponent)
  },
  {
    path: 'orders/:id',
    loadComponent: () =>
      import('./pages/order-detail/order-detail.component')
        .then(m => m.OrderDetailComponent)
  },
  { path: '', redirectTo: 'orders', pathMatch: 'full' }
];
