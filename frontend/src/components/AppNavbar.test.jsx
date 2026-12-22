import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { describe, expect, it, vi } from 'vitest';
import AuthProvider from '../context/AuthProvider';
import { routes } from '../routes';
import { getCurrentUser, logout } from '../services/authService';
import { ADMIN, CUSTOMER, EMPLOYEE, renderApp } from '../test-utils';

vi.mock('../services/authService', () => ({ getCurrentUser: vi.fn(), login: vi.fn(), logout: vi.fn() }));

vi.mock('../services/orderService', async (importOriginal) => ({
  ...(await importOriginal()),
  getMyOrders: vi.fn().mockResolvedValue({ content: [], page: { number: 0, totalPages: 0 } }),
}));

vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getProductPage: vi.fn().mockResolvedValue({ content: [], page: { number: 0, totalPages: 0 } }),
}));

// Text of the links; the logo link is named by the alt text of its image
// Links of the pages (the cart link is checked on its own)
function navLinks() {
  return screen
    .getAllByRole('link')
    .filter((link) => !link.getAttribute('aria-label')?.startsWith('Carrito'))
    .map((link) => link.textContent || link.querySelector('img')?.alt);
}

// The button with the picture and the name of the user, which opens their menu
function userMenuButton(user) {
  return screen.getByRole('button', { name: `Menú de ${user.name}` });
}

describe('AppNavbar', () => {
  it('shows the log in link to anonymous users', () => {
    renderApp('/');
    expect(navLinks()).toEqual(['Kombo', 'Carta']);
    expect(screen.getByRole('button', { name: 'Iniciar sesión' })).toHaveAttribute('href', '/login');
    expect(screen.queryByRole('button', { name: 'Cerrar sesión' })).not.toBeInTheDocument();
  });

  it.each([
    ['Cliente', CUSTOMER],
    ['Empleado', EMPLOYEE],
    ['Administrador', ADMIN],
  ])('shows the name and opens a menu with the role, Mi perfil and the log out button to the role %s', (role, user) => {
    renderApp('/', { user });
    expect(screen.getByRole('navigation')).toHaveTextContent(user.name);
    expect(screen.queryByRole('button', { name: 'Iniciar sesión' })).not.toBeInTheDocument();

    fireEvent.click(userMenuButton(user));

    const navbar = screen.getByRole('navigation');
    expect(navbar).toHaveTextContent(role);
    expect(navbar).toHaveTextContent(user.email);
    expect(screen.getByRole('link', { name: 'Mi perfil' })).toHaveAttribute('href', '/profile/settings');
    expect(screen.getByRole('button', { name: 'Cerrar sesión' })).toBeVisible();
  });

  it('hides the log in button on the log in page', () => {
    renderApp('/login');
    expect(screen.getAllByRole('button', { name: 'Iniciar sesión' })).toHaveLength(1);
  });

  it('shows the order history to customers, without the Administración menu', () => {
    renderApp('/', { user: CUSTOMER });
    expect(navLinks()).toEqual(['Kombo', 'Carta', 'Mis pedidos']);
    expect(screen.queryByRole('button', { name: 'Administración' })).not.toBeInTheDocument();
  });

  it('marks only "Mi perfil" as the current page in the settings of a customer', async () => {
    renderApp('/profile/settings', { user: CUSTOMER });
    await screen.findByRole('heading', { name: 'Mi perfil' });
    fireEvent.click(userMenuButton(CUSTOMER));
    expect(screen.getByRole('link', { name: 'Mi perfil' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('link', { name: 'Mis pedidos' })).not.toHaveAttribute('aria-current');
  });

  it('keeps a long name next to the profile picture, on one line', () => {
    const name = 'Maximiliana Guadalupe Fernández de la Concepción';
    renderApp('/', { user: { ...CUSTOMER, name } });
    const nameText = within(screen.getByRole('navigation')).getByText(name);
    expect(nameText).toHaveClass('user-name-text');
    expect(nameText.previousElementSibling).toHaveClass('user-avatar');
  });

  it('shows the orders and the inventory to employees, and their profile in the menu of the user', () => {
    renderApp('/', { user: EMPLOYEE });
    expect(navLinks()).toEqual(['Kombo', 'Carta', 'Pedidos', 'Inventario']);
    expect(screen.getByRole('link', { name: 'Inventario' })).toHaveAttribute('href', '/inventory');
    fireEvent.click(userMenuButton(EMPLOYEE));
    // No intermediate profile page: the settings of the account open directly
    expect(screen.getByRole('link', { name: 'Mi perfil' })).toHaveAttribute('href', '/profile/settings');
  });

  it('groups the pages of the administrator in the Administración menu', () => {
    renderApp('/', { user: ADMIN });
    expect(navLinks()).toEqual(['Kombo', 'Carta', 'Pedidos']);

    fireEvent.click(screen.getByRole('button', { name: 'Administración' }));

    expect(navLinks()).toEqual(['Kombo', 'Carta', 'Pedidos', 'Productos', 'Inventario', 'Usuarios', 'Datos', 'Ajustes']);
    expect(screen.getByRole('link', { name: 'Datos' })).toHaveAttribute('href', '/admin/sales');
    expect(screen.getByRole('link', { name: 'Inventario' })).toHaveAttribute('href', '/admin/ingredients');
  });

  it('marks the Administración menu on the pages of the administrator', async () => {
    renderApp('/admin/settings', { user: ADMIN });
    expect(await screen.findByRole('button', { name: 'Administración' })).toHaveClass('active');
  });

  it('links the cart counter to the cart page', () => {
    renderApp('/');
    expect(screen.getByRole('link', { name: 'Carrito: 0 productos' })).toHaveAttribute('href', '/cart');
  });

  // Real AuthProvider: the session really ends, so ProtectedRoute could redirect to the log in page
  it('goes to the menu when logging out from a protected page', async () => {
    getCurrentUser.mockResolvedValue(CUSTOMER);
    logout.mockResolvedValue(null);
    const router = createMemoryRouter(routes, { initialEntries: ['/profile'] });
    render(
      <AuthProvider>
        <RouterProvider router={router} />
      </AuthProvider>,
    );

    fireEvent.click(await screen.findByRole('button', { name: 'Menú de Lucía' }));
    fireEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }));

    expect(await screen.findByText('Has cerrado sesión.')).toBeInTheDocument();
    await waitFor(() => expect(logout).toHaveBeenCalled());
    expect(router.state.location.pathname).toBe('/');
    expect(screen.getByRole('button', { name: 'Iniciar sesión' })).toBeInTheDocument();
  });

  it('logs out and shows a confirmation', async () => {
    const { auth } = renderApp('/', { user: CUSTOMER, logout: vi.fn().mockResolvedValue() });

    fireEvent.click(userMenuButton(CUSTOMER));
    fireEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }));

    await waitFor(() => expect(auth.logout).toHaveBeenCalled());
    expect(await screen.findByText('Has cerrado sesión.')).toBeInTheDocument();
  });
});
