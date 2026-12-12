import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { quoteLines } from '../services/orderService';
import { getProduct, getProductPage } from '../services/productService';
import { fakeQuote, renderApp } from '../test-utils';

vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getProductPage: vi.fn(),
  getProduct: vi.fn(),
}));
vi.mock('../services/orderService', async (importOriginal) => ({
  ...(await importOriginal()),
  quoteLines: vi.fn(),
}));

const COLA = { id: 4, name: 'Refresco de cola', price: 2.2, category: 'Drinks', sizes: ['SMALL', 'MEDIUM', 'LARGE'], customizable: false };
const OPEN_MENU = { id: 9, name: 'Kombo a tu gusto', price: 10.5, category: 'Combos', sizes: ['SMALL', 'MEDIUM', 'LARGE'], customizable: true };
const FRIES = { id: 5, name: 'Patatas fritas', price: 2.95 };
const BURGER = { id: 1, name: 'Hamburguesa clásica', price: 8.5, category: 'Burgers', sizes: [], customizable: false };
const COLA_DETAIL = { ...COLA, description: '', combo: false, ingredients: [], choiceGroups: [] };

// Detail of the open kombo: a slot with two burgers
const OPEN_MENU_DETAIL = {
  ...OPEN_MENU,
  description: '',
  combo: true,
  ingredients: [],
  products: [],
  choiceGroups: [
    {
      id: 10,
      name: 'Hamburguesa',
      numberOfChoices: 2,
      allDrinks: false,
      options: [BURGER, { id: 6, name: 'Hamburguesa de pollo', price: 7.9 }],
      defaultProduct: BURGER,
    },
    // A single option: shown without a selector
    { id: 11, name: 'Acompañamiento', numberOfChoices: 1, allDrinks: false, options: [FRIES], defaultProduct: FRIES },
  ],
};

function card(name) {
  return within(screen.getByRole('heading', { name }).closest('article'));
}

// The cards of the menu on the home page: "Añadir" adds the product, and the rest of the card opens its detail
describe('ProductCard', () => {
  beforeEach(() => {
    getProductPage.mockReset().mockResolvedValue({
      content: [BURGER, COLA, OPEN_MENU],
      page: { size: 10, number: 0, totalElements: 3, totalPages: 1 },
    });
    getProduct.mockReset().mockImplementation((id) => Promise.resolve(id === 4 ? COLA_DETAIL : OPEN_MENU_DETAIL));
    quoteLines.mockReset().mockImplementation(fakeQuote({ 1: BURGER, 4: COLA, 5: FRIES, 9: OPEN_MENU }));
  });

  // A burger has nothing to choose: it is added at once
  it('adds a product without sizes or groups with "Añadir" without leaving the menu, and counts its units', async () => {
    const { router } = renderApp('/');
    await screen.findByRole('heading', { name: 'Hamburguesa clásica' });

    fireEvent.click(card('Hamburguesa clásica').getByRole('button', { name: 'Añadir Hamburguesa clásica al carrito' }));

    // Once it is in the cart, the button becomes a counter: "+" adds one more and "−" removes one
    const counter = within(
      await card('Hamburguesa clásica').findByRole('group', { name: 'Unidades de Hamburguesa clásica en el carrito' }),
    );
    expect(counter.getByText('1')).toBeInTheDocument();
    fireEvent.click(counter.getByRole('button', { name: 'Añadir Hamburguesa clásica al carrito' }));
    expect(await counter.findByText('2')).toBeInTheDocument();
    expect(screen.getByTestId('cart-count')).toHaveTextContent('2');
    fireEvent.click(counter.getByRole('button', { name: 'Quitar una unidad de Hamburguesa clásica' }));
    expect(counter.getByText('1')).toBeInTheDocument();
    expect(screen.getByTestId('cart-count')).toHaveTextContent('1');
    // The other products have no counter
    expect(
      card('Refresco de cola').queryByRole('group', { name: 'Unidades de Refresco de cola en el carrito' }),
    ).not.toBeInTheDocument();
    // Without units, the "Añadir" button comes back
    fireEvent.click(counter.getByRole('button', { name: 'Quitar una unidad de Hamburguesa clásica' }));
    expect(
      card('Hamburguesa clásica').queryByRole('group', { name: 'Unidades de Hamburguesa clásica en el carrito' }),
    ).not.toBeInTheDocument();
    expect(card('Hamburguesa clásica').getByRole('button', { name: 'Añadir Hamburguesa clásica al carrito' }))
      .toHaveTextContent('Añadir');
    expect(screen.getByTestId('cart-count')).toHaveTextContent('0');
    expect(router.state.location.pathname).toBe('/');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(quoteLines).toHaveBeenCalledWith([{ productId: 1, quantity: 1, size: null, choices: [] }]);
  });

  it('opens the screen to choose the size of a drink', async () => {
    renderApp('/');
    await screen.findByRole('heading', { name: 'Refresco de cola' });

    fireEvent.click(card('Refresco de cola').getByRole('button', { name: 'Añadir Refresco de cola al carrito' }));

    const dialog = within(await screen.findByRole('dialog'));
    expect(dialog.getByRole('heading', { name: 'Refresco de cola' })).toBeInTheDocument();
    expect(dialog.getByText('Elige el tamaño que prefieras.')).toBeInTheDocument();
    fireEvent.click(dialog.getByRole('radio', { name: /^Grande/ }));
    fireEvent.click(dialog.getByRole('button', { name: /^Añadir al carrito/ }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByTestId('cart-count')).toHaveTextContent('1');
    expect(quoteLines).toHaveBeenLastCalledWith([{ productId: 4, quantity: 1, size: 'LARGE', choices: [] }]);
    // The counter of the card counts the units of every size
    expect(card('Refresco de cola').getByRole('group', { name: 'Unidades de Refresco de cola en el carrito' }))
      .toHaveTextContent('1');
  });

  it('opens the detail of the product from the rest of the card', async () => {
    const { router } = renderApp('/');
    await screen.findByRole('heading', { name: 'Refresco de cola' });

    fireEvent.click(card('Refresco de cola').getByRole('link', { name: 'Refresco de cola' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/products/4'));
  });

  it('opens the customization screen of a kombo, with a counter in each option of a group of two choices', async () => {
    renderApp('/');
    await screen.findByRole('heading', { name: 'Kombo a tu gusto' });

    fireEvent.click(card('Kombo a tu gusto').getByRole('button', { name: 'Añadir Kombo a tu gusto al carrito' }));

    const dialog = within(await screen.findByRole('dialog'));
    expect(getProduct).toHaveBeenCalledWith(9);
    // A group with a single option is shown as included, without anything to choose
    expect(dialog.getByRole('region', { name: 'Incluye' })).toHaveTextContent('Patatas fritas');
    const burgers = within(dialog.getByRole('group', { name: 'Hamburguesa' }));
    expect(burgers.getByText('Elige 2. Puedes repetir. Llevas 2 de 2.')).toBeInTheDocument();
    expect(burgers.getByRole('group', { name: 'Unidades de Hamburguesa clásica' })).toHaveTextContent('2');
    // With 2 of 2 chosen, no more can be added; after removing one, the button waits until the group is complete
    expect(burgers.getByRole('button', { name: 'Añadir Hamburguesa de pollo' })).toBeDisabled();
    fireEvent.click(burgers.getByRole('button', { name: 'Quitar Hamburguesa clásica' }));
    expect(dialog.getByText('Te falta elegir: hamburguesa')).toBeInTheDocument();
    expect(dialog.getByRole('button', { name: /^Añadir al carrito/ })).toBeDisabled();
    fireEvent.click(burgers.getByRole('button', { name: 'Añadir Hamburguesa de pollo' }));
    fireEvent.click(dialog.getByRole('button', { name: /^Añadir al carrito/ }));

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByTestId('cart-count')).toHaveTextContent('1');
    expect(quoteLines).toHaveBeenLastCalledWith([
      {
        productId: 9,
        quantity: 1,
        size: 'SMALL',
        choices: [
          { groupId: 10, productId: 1 },
          { groupId: 10, productId: 6 },
          { groupId: 11, productId: 5 },
        ],
      },
    ]);
  });
});
