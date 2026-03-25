import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { Observable } from 'rxjs';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { InputNumberModule } from 'primeng/inputnumber';
import { DividerModule } from 'primeng/divider';
import { TableModule } from 'primeng/table';

import { CartItem } from '../../../../core/models';
import { AppState } from '../../../../store/app.state';
import {
  selectCartItems,
  selectCartTotal,
  selectCartLoading
} from '../../store/cart.selectors';
import {
  removeFromCart,
  updateQuantity,
  placeOrder,
  clearCart
} from '../../store/cart.actions';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    CardModule,
    ButtonModule,
    InputNumberModule,
    DividerModule,
    TableModule
  ],
  templateUrl: './cart.component.html',
  styleUrl: './cart.component.scss'
})
export class CartComponent {

  items$: Observable<CartItem[]>;
  total$: Observable<number>;
  loading$: Observable<boolean>;

  constructor(private store: Store<AppState>) {
    this.items$ = this.store.select(selectCartItems);
    this.total$ = this.store.select(selectCartTotal);
    this.loading$ = this.store.select(selectCartLoading);
  }

  updateQty(productId: string, quantity: number | null): void {
    if (!quantity || quantity <= 0) {
      this.store.dispatch(removeFromCart({ productId }));
    } else {
      this.store.dispatch(updateQuantity({ productId, quantity }));
    }
  }

  remove(productId: string): void {
    this.store.dispatch(removeFromCart({ productId }));
  }

  clear(): void {
    this.store.dispatch(clearCart());
  }

  checkout(): void {
    this.store.dispatch(placeOrder());
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL'
    }).format(price);
  }
}
