import { useCallback, useContext, useEffect, useMemo, useReducer, useState } from 'react';
import { AuthContext } from './AuthContext';
import { CartContext } from './CartContext';
import { cartCount, cartReducer, cartSubtotal, toCartItem } from './cartReducer';

// The cart is kept in the tab of the browser (sessionStorage), so anonymous users also have one and it is not lost
// when the page is reloaded, but it is not kept between sessions: it is emptied when the browser (or the tab) is
// closed, when the user logs out (or the session ends) and when another user logs in. An anonymous user who logs in
// keeps the cart, so they can log in to place the order. Each item is { key, product: { id, name, price }, size, choices, unitPrice, quantity }.
// A cart saved before the sizes ({ product, quantity }) is still read: its items get a key and their price.
export const CART_STORAGE_KEY = 'kombo.cart';

function isValidItem(item) {
  return item?.product?.id != null && Number.isInteger(item.quantity) && item.quantity > 0;
}

function readStoredItems() {
  try {
    const items = JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY));
    return Array.isArray(items) ? items.filter(isValidItem).map((item) => toCartItem(item)) : [];
  } catch {
    return [];
  }
}

export default function CartProvider({ children }) {
  const [items, dispatch] = useReducer(cartReducer, undefined, readStoredItems);
  // Id of the logged in user the cart belongs to (null: anonymous). Without a session provider (some tests) the cart
  // is anonymous.
  const auth = useContext(AuthContext);
  const [owner, setOwner] = useState(null);
  const userId = auth?.user?.id ?? null;
  // Derived state: when the logged in user logs out or changes, the cart is emptied. Nothing changes while the session
  // is being read after reloading the page.
  if (!auth?.loading && userId !== owner) {
    if (owner !== null) {
      dispatch({ type: 'clear' });
    }
    setOwner(userId);
  }

  useEffect(() => {
    try {
      sessionStorage.setItem(CART_STORAGE_KEY, JSON.stringify(items));
    } catch {
      // Storage can be full or disabled; the cart still works until the page is closed
    }
  }, [items]);

  // line: a priced line of the server (POST /api/v1/quotes)
  const addItem = useCallback((line, quantity) => dispatch({ type: 'add', line, quantity }), []);
  const replaceItems = useCallback((lines) => dispatch({ type: 'replace', lines }), []);
  const updateQuantity = useCallback((key, quantity) => dispatch({ type: 'setQuantity', key, quantity }), []);
  const removeItem = useCallback((key) => dispatch({ type: 'remove', key }), []);
  const clearCart = useCallback(() => dispatch({ type: 'clear' }), []);

  const value = useMemo(
    () => ({
      items,
      count: cartCount(items),
      subtotal: cartSubtotal(items),
      addItem,
      replaceItems,
      updateQuantity,
      removeItem,
      clearCart,
    }),
    [items, addItem, replaceItems, updateQuantity, removeItem, clearCart],
  );

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}
