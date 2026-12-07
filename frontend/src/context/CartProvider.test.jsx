import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { useCart } from './CartContext';
import { AuthContext } from './AuthContext';
import CartProvider, { CART_STORAGE_KEY } from './CartProvider';

// Lines priced by the server (POST /api/v1/quotes)
const BURGER = {
  key: '1||',
  product: { id: 1, name: 'Test Burger', price: 5, description: 'Not stored in the cart' },
  quantity: 1,
  size: null,
  unitPrice: 5,
  choices: [],
};
const DRINK = { key: '2|SMALL|', product: { id: 2, name: 'Test Drink', price: 1.5 }, quantity: 1, size: 'SMALL', unitPrice: 1.5, choices: [] };

function Probe() {
  const { items, count, subtotal, addItem, updateQuantity, removeItem, clearCart } = useCart();
  return (
    <>
      <p>{count} units</p>
      <p>{subtotal} euros</p>
      <ul>
        {items.map((item) => (
          <li key={item.key}>
            {item.product.name} x{item.quantity}
          </li>
        ))}
      </ul>
      <button type="button" onClick={() => addItem(BURGER)}>burger</button>
      <button type="button" onClick={() => addItem(DRINK, 3)}>drinks</button>
      <button type="button" onClick={() => updateQuantity('1||', 4)}>four burgers</button>
      <button type="button" onClick={() => removeItem('2|SMALL|')}>remove drinks</button>
      <button type="button" onClick={clearCart}>clear</button>
    </>
  );
}

// The cart inside a session: { user, loading } as given by AuthProvider
function withSession(session) {
  return (
    <AuthContext.Provider value={session}>
      <CartProvider>
        <Probe />
      </CartProvider>
    </AuthContext.Provider>
  );
}

function renderWithSession(session) {
  return render(withSession(session));
}

function renderCart() {
  return render(<CartProvider><Probe /></CartProvider>);
}

function cartLines() {
  return screen.queryAllByRole('listitem').map((item) => item.textContent);
}

describe('CartProvider', () => {
  it('adds products and sums the units of the same product', () => {
    renderCart();
    expect(screen.getByText('0 units')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'burger' }));
    fireEvent.click(screen.getByRole('button', { name: 'burger' }));
    fireEvent.click(screen.getByRole('button', { name: 'drinks' }));

    expect(screen.getByText('5 units')).toBeInTheDocument();
    expect(screen.getByText('14.5 euros')).toBeInTheDocument();
    expect(cartLines()).toEqual(['Test Burger x2', 'Test Drink x3']);
  });

  it('changes quantities, removes products and empties the cart', () => {
    renderCart();
    fireEvent.click(screen.getByRole('button', { name: 'burger' }));
    fireEvent.click(screen.getByRole('button', { name: 'drinks' }));

    fireEvent.click(screen.getByRole('button', { name: 'four burgers' }));
    expect(cartLines()).toEqual(['Test Burger x4', 'Test Drink x3']);

    fireEvent.click(screen.getByRole('button', { name: 'remove drinks' }));
    expect(cartLines()).toEqual(['Test Burger x4']);
    expect(screen.getByText('20 euros')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'clear' }));
    expect(cartLines()).toEqual([]);
    expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toEqual([]);
  });

  it('keeps the cart in sessionStorage, so it survives a reload of the page', () => {
    const { unmount } = renderCart();
    fireEvent.click(screen.getByRole('button', { name: 'burger' }));
    fireEvent.click(screen.getByRole('button', { name: 'four burgers' }));
    unmount();

    expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toEqual([
      { key: '1||', product: { id: 1, name: 'Test Burger', price: 5 }, size: null, choices: [], unitPrice: 5, quantity: 4 },
    ]);
    renderCart();
    expect(screen.getByText('4 units')).toBeInTheDocument();
  });

  // A cart saved before the sizes and the open kombos ({ product, quantity }) still loads
  it('starts empty when the stored cart is not valid and skips wrong items', () => {
    sessionStorage.setItem(CART_STORAGE_KEY, 'not json');
    const { unmount } = renderCart();
    expect(screen.getByText('0 units')).toBeInTheDocument();
    unmount();

    sessionStorage.setItem(
      CART_STORAGE_KEY,
      JSON.stringify([{ product: { id: 2, name: 'Test Drink', price: 1.5 }, quantity: 2 }, { quantity: 3 }, null]),
    );
    renderCart();
    expect(cartLines()).toEqual(['Test Drink x2']);
  });

  // The cart is not kept between sessions: it is in sessionStorage (emptied when the browser is closed), and it is
  // emptied when the user logs out or another user logs in
  it('is not kept in localStorage, which survives closing the browser', () => {
    renderCart();
    fireEvent.click(screen.getByRole('button', { name: 'burger' }));

    expect(localStorage.getItem(CART_STORAGE_KEY)).toBeNull();
    expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toHaveLength(1);
  });

  it('keeps the cart of an anonymous user who logs in, and empties it when the user logs out', () => {
    const { rerender } = renderWithSession({ user: null, loading: true });
    fireEvent.click(screen.getByRole('button', { name: 'burger' }));

    rerender(withSession({ user: null, loading: false }));
    rerender(withSession({ user: { id: 2 }, loading: false }));
    expect(cartLines()).toEqual(['Test Burger x1']);

    rerender(withSession({ user: null, loading: false }));
    expect(cartLines()).toEqual([]);
    expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toEqual([]);
  });

  it('empties the cart when another user logs in, but not while the session is read after a reload', () => {
    const { rerender } = renderWithSession({ user: { id: 2 }, loading: false });
    fireEvent.click(screen.getByRole('button', { name: 'drinks' }));

    rerender(withSession({ user: { id: 2 }, loading: true }));
    expect(cartLines()).toEqual(['Test Drink x3']);

    rerender(withSession({ user: { id: 3 }, loading: false }));
    expect(cartLines()).toEqual([]);
  });

  it('fails when used outside the provider', () => {
    const consoleError = console.error;
    console.error = () => {};
    expect(() => render(<Probe />)).toThrow('useCart must be used inside a CartProvider');
    console.error = consoleError;
  });
});
