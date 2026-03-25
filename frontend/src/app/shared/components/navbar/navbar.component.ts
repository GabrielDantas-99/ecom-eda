import { Component, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { Observable } from 'rxjs';

import { ToolbarModule } from 'primeng/toolbar';
import { ButtonModule } from 'primeng/button';
import { BadgeModule } from 'primeng/badge';
import { AvatarModule } from 'primeng/avatar';
import { MenuModule } from 'primeng/menu';
import { MenuItem } from 'primeng/api';

import { AuthService } from '../../../core/auth/auth.service';
import { selectCartItemCount } from '../../../features/checkout/store/cart.selectors';
import { AppState } from '../../../store/app.state';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    ToolbarModule,
    ButtonModule,
    BadgeModule,
    AvatarModule,
    MenuModule
  ],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.scss'
})
export class NavbarComponent implements OnInit {

  cartCount$: Observable<number>;
  userMenuItems: MenuItem[] = [];

  constructor(
    public auth: AuthService,
    private store: Store<AppState>,
    private router: Router
  ) {
    this.cartCount$ = this.store.select(selectCartItemCount);
  }

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.buildUserMenu();
    }
  }

  private buildUserMenu(): void {
    const profile = this.auth.userProfile();
    this.userMenuItems = [
      { label: profile?.email ?? '', disabled: true },
      { separator: true },
      {
        label: 'Meus Pedidos',
        icon: 'pi pi-list',
        command: () => this.router.navigate(['/profile/orders'])
      },
      { separator: true },
      {
        label: 'Sair',
        icon: 'pi pi-sign-out',
        command: () => this.auth.logout()
      }
    ];
  }

  login(): void {
    this.auth.login();
  }
}
