import { createReducer, on } from '@ngrx/store';
import { CartItem } from '../../../core/models';
import * as CartActions from './cart.actions';

export interface CartState {
  items: CartItem[];
  loading: boolean;
  error: string | null;
}

const initialState: CartState = {
  items: [],
  loading: false,
  error: null
};

export const cartReducer = createReducer(
  initialState,

  on(CartActions.addToCart, (state, { product, quantity }) => {
    const existing = state.items.find(i => i.product.id === product.id);
    if (existing) {
      return {
        ...state,
        items: state.items.map(i =>
          i.product.id === product.id
            ? { ...i, quantity: i.quantity + quantity }
            : i
        )
      };
    }
    return { ...state, items: [...state.items, { product, quantity }] };
  }),

  on(CartActions.removeFromCart, (state, { productId }) => ({
    ...state,
    items: state.items.filter(i => i.product.id !== productId)
  })),

  on(CartActions.updateQuantity, (state, { productId, quantity }) => ({
    ...state,
    items: state.items.map(i =>
      i.product.id === productId ? { ...i, quantity } : i
    )
  })),

  on(CartActions.clearCart, state => ({ ...state, items: [] })),
  on(CartActions.placeOrder, state => ({ ...state, loading: true, error: null })),
  on(CartActions.placeOrderSuccess, state => ({ ...state, loading: false, items: [] })),
  on(CartActions.placeOrderFailure, (state, { error }) => ({ ...state, loading: false, error }))
);
