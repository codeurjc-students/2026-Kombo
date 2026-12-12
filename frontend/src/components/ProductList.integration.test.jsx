import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router';
import CartProvider from '../context/CartProvider';
import ProductList from './ProductList';

function Wrapper({ children }) {
  return (
    <MemoryRouter>
      <CartProvider>{children}</CartProvider>
    </MemoryRouter>
  );
}

// Integration test: uses the real service and the real REST API.
// The backend must be running with the sample data, by default on https://localhost
// (KOMBO_BACKEND_URL changes it).
describe('ProductList with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  it('renders the sample products returned by the backend', async () => {
    render(<ProductList />, { wrapper: Wrapper });

    expect(await screen.findByRole('heading', { name: 'Hamburguesa clásica' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Hamburguesa de pollo' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Patatas fritas' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Refresco de cola' })).toBeInTheDocument();
  });

  it('shows only the combos of the "Kombos" category', async () => {
    render(<ProductList />, { wrapper: Wrapper });
    await screen.findByRole('heading', { name: 'Hamburguesa clásica' });

    fireEvent.click(screen.getByRole('button', { name: 'Kombos' }));

    expect(await screen.findByRole('heading', { name: 'Kombo familiar' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Kombo clásico' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Kombo de pollo' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Hamburguesa clásica' })).not.toBeInTheDocument();
  });

  it('shows the products whose name contains the search, without taking into account the accents', async () => {
    render(<ProductList />, { wrapper: Wrapper });
    await screen.findByRole('heading', { name: 'Hamburguesa clásica' });

    fireEvent.change(screen.getByRole('searchbox', { name: 'Buscar productos' }), { target: { value: 'clasic' } });

    // "Kombo clásico" is already in the first page of the whole menu: wait until the other products leave the list,
    // and then for the results of the search
    await waitFor(() => expect(screen.queryByRole('heading', { name: 'Patatas fritas' })).not.toBeInTheDocument());
    expect(await screen.findByRole('heading', { name: 'Hamburguesa clásica' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Kombo clásico' })).toBeInTheDocument();
  });

  // The first page has the 10 first sample products; "Kombo de pollo" (the 11th) comes with the next page
  it('loads the next products with "Más resultados"', async () => {
    render(<ProductList />, { wrapper: Wrapper });
    await screen.findByRole('heading', { name: 'Hamburguesa clásica' });
    expect(screen.queryByRole('heading', { name: 'Kombo de pollo' })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Más resultados' }));

    expect(await screen.findByRole('heading', { name: 'Kombo de pollo' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Hamburguesa clásica' })).toBeInTheDocument();
  });
});
