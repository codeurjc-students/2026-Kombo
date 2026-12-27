import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router';
import CartProvider, { CART_STORAGE_KEY } from '../context/CartProvider';
import { getProductPage, getRecommendations } from '../services/productService';
import CartRecommendations from './CartRecommendations';

function recommendedNames() {
  return screen.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent);
}

function renderSection() {
  render(
    <MemoryRouter>
      <CartProvider>
        <CartRecommendations />
      </CartProvider>
    </MemoryRouter>,
  );
}

// Integration test: real component and service with the real REST API (backend running with the sample data)
describe('CartRecommendations with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  it('recommends the products that are not in the cart, and the next one when one of them is added', async () => {
    const { content: products } = await getProductPage({ search: 'Agua' });
    const water = products.find((product) => product.name === 'Agua');
    const { content: expected } = await getRecommendations([water.id], 5);
    const names = expected.map((product) => product.name);
    sessionStorage.setItem(CART_STORAGE_KEY, JSON.stringify([{ product: water, quantity: 1 }]));

    renderSection();

    expect(await screen.findByRole('heading', { name: 'Te puede interesar' })).toBeInTheDocument();
    expect(recommendedNames()).toEqual(names.slice(0, 4));
    expect(names).not.toContain('Agua');

    // Every sample product has something to choose: the window opens with the default options
    fireEvent.click(screen.getByRole('button', { name: `Añadir ${names[0]} al carrito` }));
    const dialog = within(await screen.findByRole('dialog'));
    const add = await dialog.findByRole('button', { name: /^Añadir al carrito/ });
    await waitFor(() => expect(add).toBeEnabled());
    fireEvent.click(add);

    await waitFor(() => expect(recommendedNames()).toEqual(names.slice(1, 5)));
  });

  it('recommends the best-selling products when the cart is empty', async () => {
    const { content: expected } = await getRecommendations([]);

    renderSection();

    expect(await screen.findByRole('heading', { name: 'Te puede interesar' })).toBeInTheDocument();
    expect(recommendedNames()).toEqual(expected.map((product) => product.name));
    expect(expected).toHaveLength(4);
  });
});
