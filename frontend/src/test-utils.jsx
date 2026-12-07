import { fireEvent, render, screen } from '@testing-library/react';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { vi } from 'vitest';
import { AuthContext } from './context/AuthContext';
import { routes } from './routes';

// Renders the real routes of the application at a URL, with a fake session
export function renderApp(
  url,
  { user = null, loading = false, login = vi.fn(), signUp = vi.fn(), logout = vi.fn(), refreshUser = vi.fn() } = {},
) {
  const router = createMemoryRouter(routes, { initialEntries: [url] });
  const auth = { user, loading, login, signUp, logout, refreshUser };
  render(
    <AuthContext.Provider value={auth}>
      <RouterProvider router={router} />
    </AuthContext.Provider>,
  );
  return { router, auth };
}

export const CUSTOMER = { id: 2, name: 'Lucía', surname: 'García', email: 'customer@kombo.com', role: 'CUSTOMER', addresses: [] };
export const EMPLOYEE = { id: 3, name: 'Carlos', surname: 'López', email: 'employee@kombo.com', role: 'EMPLOYEE', addresses: [] };
export const ADMIN = { id: 1, name: 'Admin', surname: 'Kombo', email: 'admin@kombo.com', role: 'ADMIN', addresses: [] };

// Fake answer of POST /api/v1/quotes (quoteLines) for the unit tests: each line at the price of its product in
// prices (by product id), with the key the server gives it. The real prices are tested in the backend.
export function fakeQuote(products) {
  return (lines) =>
    Promise.resolve({
      lines: lines.map((line) => {
        const id = line.product?.id ?? line.productId;
        const choices = line.choices ?? [];
        const key = `${id}|${line.size ?? ''}|${choices.map((choice) => `${choice.groupId}:${choice.productId}`).sort().join(',')}`;
        return { key, product: products[id], quantity: line.quantity, size: line.size ?? null, unitPrice: products[id].price, choices };
      }),
      warnings: [],
    });
}

// Chooses an option of a SearchableSelect as a user does: opens it, writes part of the text and clicks the option
export function chooseOption(label, text) {
  const input = screen.getByRole('combobox', { name: label });
  fireEvent.focus(input);
  fireEvent.change(input, { target: { value: text } });
  fireEvent.mouseDown(screen.getByRole('option', { name: (name) => name.startsWith(text) }));
}
