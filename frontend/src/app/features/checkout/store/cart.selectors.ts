import { createSelector } from '@ngrx/store';
import { AppState } from '../../../store/app.state';

export const selectCartState = (state: AppState) => state.cart;

export const selectCartItems = createSelector(selectCartState, s => s.items);

export const selectCartItemCount = createSelector(
  selectCartItems,
  items => items.reduce((acc, item) => acc + item.quantity, 0)
);

export const selectCartTotal = createSelector(
  selectCartItems,
  items => items.reduce((acc, item) => acc + item.product.price * item.quantity, 0)
);

export const selectCartLoading = createSelector(selectCartState, s => s.loading);
