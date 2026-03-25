import { createAction, props } from '@ngrx/store';
import { Product } from '../../../core/models';

export const addToCart = createAction(
  '[Cart] Add Item',
  props<{ product: Product; quantity: number }>()
);

export const removeFromCart = createAction(
  '[Cart] Remove Item',
  props<{ productId: string }>()
);

export const updateQuantity = createAction(
  '[Cart] Update Quantity',
  props<{ productId: string; quantity: number }>()
);

export const clearCart = createAction('[Cart] Clear');

export const placeOrder = createAction('[Cart] Place Order');

export const placeOrderSuccess = createAction(
  '[Cart] Place Order Success',
  props<{ orderId: string }>()
);

export const placeOrderFailure = createAction(
  '[Cart] Place Order Failure',
  props<{ error: string }>()
);
