import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { CART_STORAGE_KEY } from '../context/CartProvider';
import { quoteLines } from '../services/orderService';
import { getProduct, getRecommendations } from '../services/productService';
import { getSettings } from '../services/settingsService';
import { ADMIN, fakeQuote, renderApp } from '../test-utils';

vi.mock('../services/settingsService', () => ({ getSettings: vi.fn() }));
vi.mock('../services/orderService', async (importOriginal) => ({
  ...(await importOriginal()),
  quoteLines: vi.fn(),
}));
vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getProduct: vi.fn(),
  getRecommendations: vi.fn(),
}));

const SETTINGS = { deliveryCost: 2.5, freeDeliveryThreshold: 25 };

function storeCart(items) {
  sessionStorage.setItem(CART_STORAGE_KEY, JSON.stringify(items));
}

const BURGER = { product: { id: 1, name: 'Hamburguesa clásica', price: 8.5 }, quantity: 2 };
const WATER = { product: { id: 2, name: 'Agua', price: 1.5 }, quantity: 1 };

// Recommendations: a dessert with nothing to choose, a drink with sizes and the next one
const BROWNIE = { id: 3, name: 'Brownie', price: 3, category: 'Desserts', sizes: [], customizable: false };
const COLA = { id: 4, name: 'Refresco de cola', price: 2.2, category: 'Drinks', sizes: ['SMALL', 'LARGE'], customizable: false };
const FRIES = { id: 5, name: 'Patatas fritas', price: 2.95, category: 'Sides', sizes: ['SMALL', 'LARGE'], customizable: false };

// The server: the best-selling products that are not in the cart, two at most
function recommend(excludedIds) {
  const content = [BROWNIE, COLA, FRIES].filter(({ id }) => !excludedIds.map(Number).includes(id)).slice(0, 2);
  return Promise.resolve({ content });
}

function recommendedNames() {
  const section = within(screen.getByRole('region', { name: 'Te puede interesar' }));
  return section.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent);
}

// The page text uses non-breaking spaces between the number and the € sign
function amount(testId) {
  return screen.getByTestId(testId).textContent.replaceAll(' ', ' ');
}

describe('CartPage', () => {
  beforeEach(() => {
    getSettings.mockReset().mockResolvedValue(SETTINGS);
    // Without the server, the cart keeps the prices it has
    quoteLines.mockReset().mockRejectedValue(new Error('offline'));
    getProduct.mockReset();
    getRecommendations.mockReset().mockResolvedValue({ content: [] });
  });

  it('shows only the subtotal, because the delivery type is chosen in the checkout', async () => {
    storeCart([BURGER, WATER]);
    renderApp('/cart');

    const list = within(screen.getByRole('list', { name: 'Productos del carrito' }));
    expect(list.getByRole('link', { name: 'Hamburguesa clásica' })).toHaveAttribute('href', '/products/1');
    expect(list.getByRole('spinbutton', { name: 'Unidades de Hamburguesa clásica' })).toHaveValue(2);
    expect(amount('summary-subtotal')).toBe('18,50 €');
    expect(screen.queryByTestId('summary-delivery')).not.toBeInTheDocument();
    expect(screen.queryByTestId('summary-total')).not.toBeInTheDocument();
    // The note explains the delivery cost of home deliveries
    await waitFor(() =>
      expect(amount('delivery-note')).toContain('A domicilio, el envío cuesta 2,50 € y es gratis a partir de 25,00 €.'),
    );
    expect(screen.getByRole('button', { name: 'Tramitar pedido' })).toHaveAttribute('href', '/checkout');
  });

  it('changes the units and removes products, updating the subtotal', async () => {
    storeCart([BURGER, WATER]);
    renderApp('/cart');
    await screen.findByText(/gratis a partir de/);

    fireEvent.click(screen.getByRole('button', { name: 'Añadir una unidad de Hamburguesa clásica' }));
    expect(amount('summary-subtotal')).toBe('27,00 €');
    expect(screen.getByTestId('cart-count')).toHaveTextContent('4');

    fireEvent.change(screen.getByRole('spinbutton', { name: 'Unidades de Agua' }), { target: { value: '5' } });
    expect(amount('summary-subtotal')).toBe('33,00 €');

    fireEvent.click(screen.getByRole('button', { name: 'Quitar una unidad de Hamburguesa clásica' }));
    fireEvent.click(screen.getByRole('button', { name: 'Eliminar Agua del carrito' }));
    expect(screen.queryByText('Agua')).not.toBeInTheDocument();
    expect(amount('summary-subtotal')).toBe('17,00 €');
    expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toEqual([
      { key: '1||', product: BURGER.product, size: null, choices: [], unitPrice: 8.5, quantity: 2 },
    ]);
  });

  // A cart saved before the sizes is priced again by the server, which gives the drink its size and says which
  // products are no longer on the menu
  it('prices the cart again with the server and shows the size, the choices and the warnings', async () => {
    storeCart([BURGER, WATER]);
    quoteLines.mockResolvedValue({
      lines: [
        {
          key: '9|LARGE|10:2',
          product: { id: 9, name: 'Kombo a tu gusto', price: 10.5 },
          quantity: 2,
          size: 'LARGE',
          unitPrice: 11.5,
          choices: [{ groupId: 10, groupName: 'Bebida', productId: 2, productName: 'Agua' }],
        },
      ],
      warnings: ['«Hamburguesa clásica» ya no está en la carta: no se ha añadido.'],
    });
    renderApp('/cart');

    expect(await screen.findByText('Grande · Bebida: Agua')).toBeInTheDocument();
    expect(quoteLines).toHaveBeenCalledWith([
      expect.objectContaining({ key: '1||', quantity: 2 }),
      expect.objectContaining({ key: '2||', quantity: 1 }),
    ]);
    expect(screen.getByTestId('cart-warnings')).toHaveTextContent('ya no está en la carta');
    expect(amount('summary-subtotal')).toBe('23,00 €');
    expect(screen.queryByText('Hamburguesa clásica')).not.toBeInTheDocument();
  });

  it('shows an empty cart with a link to the menu', () => {
    renderApp('/cart');

    expect(screen.getByRole('heading', { name: 'Tu carrito está vacío' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Ver la carta' })).toHaveAttribute('href', '/');
  });

  it('still shows the cart when the delivery cost cannot be loaded', async () => {
    getSettings.mockRejectedValue(new Error('offline'));
    storeCart([WATER]);
    renderApp('/cart');

    await waitFor(() => expect(getSettings).toHaveBeenCalled());
    expect(amount('summary-subtotal')).toBe('1,50 €');
    expect(amount('delivery-note')).toBe('En el siguiente paso eliges si es para comer aquí, para llevar o a domicilio.');
  });

  it('does not let the administrator place orders', async () => {
    storeCart([WATER]);
    renderApp('/cart', { user: ADMIN });

    expect(screen.getByText('El administrador no puede hacer pedidos.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Tramitar pedido' })).not.toBeInTheDocument();
    await screen.findByText(/gratis a partir de/);
  });

  it('adds a recommended product with one click: it goes to the list and the next one takes its place', async () => {
    getRecommendations.mockImplementation(recommend);
    quoteLines.mockImplementation(fakeQuote({ 2: WATER.product, 3: BROWNIE }));
    storeCart([WATER]);
    renderApp('/cart');
    await screen.findByRole('heading', { name: 'Te puede interesar' });
    expect(recommendedNames()).toEqual(['Brownie', 'Refresco de cola']);

    fireEvent.click(screen.getByRole('button', { name: 'Añadir Brownie al carrito' }));

    await waitFor(() => expect(recommendedNames()).toEqual(['Refresco de cola', 'Patatas fritas']));
    const list = within(screen.getByRole('list', { name: 'Productos del carrito' }));
    expect(list.getByRole('spinbutton', { name: 'Unidades de Brownie' })).toHaveValue(1);
    expect(amount('summary-subtotal')).toBe('4,50 €');
    expect(getRecommendations.mock.calls).toEqual([[['2']], [['2', '3']]]);

    // Another unit of a product of the cart does not change the recommendations
    fireEvent.click(list.getByRole('button', { name: 'Añadir una unidad de Brownie' }));
    expect(getRecommendations).toHaveBeenCalledTimes(2);
    // A product that leaves the cart can be recommended again
    fireEvent.click(list.getByRole('button', { name: 'Eliminar Brownie del carrito' }));
    await waitFor(() => expect(recommendedNames()).toEqual(['Brownie', 'Refresco de cola']));
  });

  it('also recommends products in an empty cart, and the first one added starts the list', async () => {
    getRecommendations.mockImplementation(recommend);
    quoteLines.mockImplementation(fakeQuote({ 3: BROWNIE }));
    renderApp('/cart');
    const title = await screen.findByRole('heading', { name: 'Te puede interesar' });
    expect(screen.getByRole('heading', { name: 'Tu carrito está vacío' })).toBeInTheDocument();
    expect(recommendedNames()).toEqual(['Brownie', 'Refresco de cola']);

    fireEvent.click(screen.getByRole('button', { name: 'Añadir Brownie al carrito' }));

    expect(await screen.findByRole('spinbutton', { name: 'Unidades de Brownie' })).toHaveValue(1);
    expect(screen.queryByRole('heading', { name: 'Tu carrito está vacío' })).not.toBeInTheDocument();
    await waitFor(() => expect(recommendedNames()).toEqual(['Refresco de cola', 'Patatas fritas']));
    expect(getRecommendations.mock.calls).toEqual([[[]], [['3']]]);
    // The section never left the page
    expect(title).toBeInTheDocument();
  });

  it('opens the window to choose the size of a recommended product, as in the menu', async () => {
    getRecommendations.mockImplementation(recommend);
    getProduct.mockResolvedValue({ ...COLA, description: '', combo: false, ingredients: [], choiceGroups: [] });
    quoteLines.mockImplementation(fakeQuote({ 2: WATER.product, 4: COLA }));
    storeCart([WATER]);
    renderApp('/cart');

    fireEvent.click(await screen.findByRole('button', { name: 'Añadir Refresco de cola al carrito' }));
    const dialog = within(await screen.findByRole('dialog'));
    fireEvent.click(dialog.getByRole('radio', { name: /^Grande/ }));
    fireEvent.click(dialog.getByRole('button', { name: /^Añadir al carrito/ }));

    expect(await screen.findByRole('spinbutton', { name: 'Unidades de Refresco de cola' })).toHaveValue(1);
    expect(within(screen.getByRole('list', { name: 'Productos del carrito' })).getByText('Grande')).toBeInTheDocument();
    await waitFor(() => expect(recommendedNames()).toEqual(['Brownie', 'Patatas fritas']));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('shows the cart without the section when there are no recommendations or they cannot be loaded', async () => {
    getRecommendations.mockRejectedValue(new Error('offline'));
    storeCart([WATER]);
    renderApp('/cart');

    await screen.findByText(/gratis a partir de/);
    expect(screen.getByRole('list', { name: 'Productos del carrito' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Te puede interesar' })).not.toBeInTheDocument();
  });
});
