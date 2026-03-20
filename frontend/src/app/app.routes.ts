import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'catalog',
    pathMatch: 'full'
  },
  {
    path: 'catalog',
  },
  {
    path: 'checkout',
    canActivate: [authGuard]
  },
  {
    path: 'profile',
    canActivate: [authGuard]
  },
  { path: '**', redirectTo: 'catalog' }
];
