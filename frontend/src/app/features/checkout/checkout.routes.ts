import { Routes } from '@angular/router';

export const CHECKOUT_ROUTES: Routes = [
  {
    path: 'cart',
    loadComponent: () =>
      import('./pages/cart/cart.component').then(m => m.CartComponent)
  },
  {
    path: 'confirm/:orderId',
    loadComponent: () =>
      import('./pages/order-confirm/order-confirm.component')
        .then(m => m.OrderConfirmComponent)
  },
  { path: '', redirectTo: 'cart', pathMatch: 'full' }
];
