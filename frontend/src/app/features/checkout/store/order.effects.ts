import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { switchMap, map, catchError, withLatestFrom } from 'rxjs/operators';

import * as CartActions from './cart.actions';
import { selectCartItems } from './cart.selectors';
import { OrderService } from '../services/order.service';
import { AppState } from '../../../store/app.state';

/**
 * Effect funcional (NgRx 16+).
 *
 * A forma funcional usa inject() ao invés de injeção via construtor,
 * resolvendo o problema de inicialização onde this.actions$ era
 * undefined no momento em que placeOrder$ tentava usar pipe().
 */
export const placeOrderEffect = createEffect(
  (
    actions$ = inject(Actions),
    store = inject(Store<AppState>),
    orderService = inject(OrderService),
    router = inject(Router)
  ) =>
    actions$.pipe(
      ofType(CartActions.placeOrder),
      withLatestFrom(store.select(selectCartItems)),
      switchMap(([, items]) => {
        const request = {
          items: items.map(item => ({
            productId: item.product.id,
            sku: item.product.sku,
            productName: item.product.name,
            quantity: item.quantity,
            unitPrice: item.product.price
          }))
        };

        return orderService.createOrder(request).pipe(
          map(order => {
            router.navigate(['/checkout/confirm', order.id]);
            return CartActions.placeOrderSuccess({ orderId: order.id });
          }),
          catchError(error =>
            of(CartActions.placeOrderFailure({
              error: error.message ?? 'Erro ao criar pedido'
            }))
          )
        );
      })
    ),
  { functional: true }
);
