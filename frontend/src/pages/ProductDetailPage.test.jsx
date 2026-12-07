import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { getProduct } from '../services/productService';
import { ApiError } from '../services/httpClient';
import { quoteLines } from '../services/orderService';
import { fakeQuote, renderApp } from '../test-utils';

vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getProduct: vi.fn(),
}));
vi.mock('../services/orderService', async (importOriginal) => ({
  ...(await importOriginal()),
  quoteLines: vi.fn(),
}));

const BURGER = {
  id: 1,
  name: 'Hamburguesa clásica',
  price: 8.5,
  description: 'Hamburguesa de ternera con lechuga, tomate y queso',
  category: 'Burgers',
  combo: false,
  ingredients: [
    { id: 10, name: 'Carne de ternera', unit: 'unidades', quantity: 1 },
    { id: 11, name: 'Lechuga', unit: 'g', quantity: 20 },
  ],
  sizes: [],
  customizable: false,
  choiceGroups: [],
};

const COLA = { id: 4, name: 'Refresco de cola', price: 2.2, category: 'Drinks' };
const WATER = { id: 8, name: 'Agua', price: 1.5, category: 'Drinks' };
const CHICKEN = { id: 6, name: 'Hamburguesa de pollo', price: 7.9, category: 'Burgers' };

// An open kombo: a slot with two burgers and a slot with the drinks
const OPEN_MENU = {
  id: 9,
  name: 'Kombo a tu gusto',
  price: 10.5,
  description: 'Elige tu hamburguesa y tu bebida',
  category: 'Combos',
  combo: true,
  ingredients: [],
  sizes: ['SMALL', 'MEDIUM', 'LARGE'],
  customizable: true,
  choiceGroups: [
    { id: 10, name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, options: [BURGER, CHICKEN], defaultProduct: BURGER },
    { id: 11, name: 'Bebida', numberOfChoices: 1, allDrinks: true, options: [WATER, COLA], defaultProduct: COLA },
  ],
};

// Price of each size as the server would calculate it: 0,50 € more for the medium size and 1,00 € for the large one
const SUPPLEMENTS = { SMALL: 0, MEDIUM: 0.5, LARGE: 1 };
function quoteWithSizes(products) {
  return async (lines) => {
    const quote = await fakeQuote(products)(lines);
    quote.lines = quote.lines.map((line) => ({
      ...line,
      unitPrice: line.unitPrice + (SUPPLEMENTS[line.size] ?? 0),
      choices: line.choices.map((choice) => ({ ...choice, groupName: choice.groupId === 10 ? 'Hamburguesa' : 'Bebida', productName: products[choice.productId].name })),
    }));
    return quote;
  };
}

const MENU = {
  id: 3,
  name: 'Kombo clásico',
  price: 11.5,
  description: 'Hamburguesa clásica, patatas fritas y refresco de cola',
  category: 'Combos',
  combo: true,
  ingredients: [{ id: 12, name: 'Patatas', unit: 'g', quantity: 150 }],
  sizes: ['SMALL', 'MEDIUM', 'LARGE'],
  customizable: true,
  // A group with a single option (a fixed product) and a group to choose
  choiceGroups: [
    { id: 20, name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, options: [BURGER], defaultProduct: BURGER },
    {
      id: 21,
      name: 'Acompañamiento',
      numberOfChoices: 1,
      allDrinks: false,
      options: [{ id: 2, name: 'Patatas fritas' }, { id: 5, name: 'Nuggets' }],
      defaultProduct: { id: 2, name: 'Patatas fritas' },
    },
  ],
};

describe('ProductDetailPage', () => {
  beforeEach(() => {
    getProduct.mockReset();
    quoteLines.mockReset().mockImplementation(quoteWithSizes({ 1: BURGER, 4: COLA, 6: CHICKEN, 8: WATER, 9: OPEN_MENU }));
  });

  it('shows the picture, price, description and ingredients of a product', async () => {
    getProduct.mockResolvedValue(BURGER);
    renderApp('/products/1');

    expect(await screen.findByRole('heading', { level: 1, name: 'Hamburguesa clásica' })).toBeInTheDocument();
    expect(getProduct).toHaveBeenCalledWith('1');
    expect(screen.getByRole('img', { name: 'Hamburguesa clásica' })).toHaveAttribute('src', '/api/v1/products/1/image');
    expect(screen.getByText(/8,50/)).toBeInTheDocument();
    expect(screen.getByText(BURGER.description)).toBeInTheDocument();
    const ingredients = within(screen.getByRole('list', { name: 'Ingredientes' }));
    expect(ingredients.getAllByRole('listitem').map((item) => item.textContent)).toEqual(['Carne de ternera', 'Lechuga']);
    expect(screen.queryByRole('list', { name: 'Productos del kombo' })).not.toBeInTheDocument();
  });

  it('lists the groups of a combo with links to the detail of their products', async () => {
    getProduct.mockResolvedValue(MENU);
    renderApp('/products/3');

    const products = within(await screen.findByRole('list', { name: 'Productos del kombo' }));
    expect(products.getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      '1 × Hamburguesa clásica',
      '1 × Acompañamiento a elegir (Patatas fritas, Nuggets)',
    ]);
    expect(products.getByRole('link', { name: 'Patatas fritas' })).toHaveAttribute('href', '/products/2');
  });

  it('adds the product to the cart and updates the counter of the navigation bar', async () => {
    getProduct.mockResolvedValue(BURGER);
    renderApp('/products/1');
    const button = await screen.findByRole('button', { name: 'Añadir al carrito +' });
    expect(screen.getByTestId('cart-count')).toHaveTextContent('0');

    fireEvent.click(button);
    expect(await screen.findByRole('status')).toHaveTextContent('Hamburguesa clásica añadido al carrito.');
    fireEvent.click(button);

    expect(await screen.findByText(/\(2 unidades\)/)).toBeInTheDocument();
    expect(screen.getByTestId('cart-count')).toHaveTextContent('2');
    expect(screen.getByLabelText('Carrito: 2 productos')).toBeInTheDocument();
    // A product without sizes has no size selector
    expect(screen.queryByRole('group', { name: 'Tamaño' })).not.toBeInTheDocument();
  });

  it('shows the price of the chosen size, calculated by the server, and adds that size', async () => {
    getProduct.mockResolvedValue({ ...COLA, description: '', combo: false, ingredients: [], products: [], sizes: ['SMALL', 'MEDIUM', 'LARGE'], customizable: false, choiceGroups: [] });
    renderApp('/products/4');
    await screen.findByRole('heading', { level: 1, name: 'Refresco de cola' });
    expect(screen.getByTestId('product-price')).toHaveTextContent(/2,20/);

    fireEvent.click(screen.getByRole('radio', { name: 'Grande' }));

    await waitFor(() => expect(screen.getByTestId('product-price')).toHaveTextContent(/3,20/));
    fireEvent.click(screen.getByRole('button', { name: 'Añadir al carrito +' }));
    expect(await screen.findByRole('status')).toHaveTextContent('Refresco de cola (Grande) añadido al carrito.');
    expect(quoteLines).toHaveBeenLastCalledWith([{ productId: 4, quantity: 1, size: 'LARGE', choices: [] }]);
  });

  it('opens the customization screen of an open kombo with the default products chosen', async () => {
    getProduct.mockResolvedValue(OPEN_MENU);
    renderApp('/products/9');
    const slots = await screen.findByRole('list', { name: 'Productos del kombo' });
    expect(slots).toHaveTextContent('1 × Hamburguesa a elegir (Hamburguesa clásica, Hamburguesa de pollo)');

    fireEvent.click(screen.getByRole('button', { name: 'Elegir y añadir al carrito' }));
    const dialog = within(await screen.findByRole('dialog'));
    // Each group is a numbered step with its options as cards; the default one is chosen and recommended
    expect(dialog.getByRole('group', { name: 'Hamburguesa' })).toHaveTextContent('Elige 1 opción.');
    expect(dialog.getByRole('radio', { name: /^Hamburguesa clásica/ })).toBeChecked();
    expect(dialog.getByRole('radio', { name: /^Hamburguesa clásica/ }).closest('label')).toHaveTextContent('Recomendado');
    expect(dialog.getByRole('radio', { name: /^Refresco de cola/ })).toBeChecked();
    // The price of each size comes from the server
    await waitFor(() => expect(dialog.getByRole('radio', { name: /^Mediano/ }).closest('label')).toHaveTextContent('+0,50 €'));
    expect(dialog.getByRole('radio', { name: /^Pequeño/ }).closest('label')).toHaveTextContent('Sin suplemento');
    expect(dialog.getByTestId('customizer-price')).toHaveTextContent(/10,50/);

    fireEvent.click(dialog.getByRole('radio', { name: /^Hamburguesa de pollo/ }));
    fireEvent.click(dialog.getByRole('radio', { name: /^Agua/ }));
    fireEvent.click(dialog.getByRole('radio', { name: /^Mediano/ }));
    // Two units: the button shows the total
    fireEvent.click(dialog.getByRole('button', { name: 'Añadir una unidad' }));
    await waitFor(() => expect(dialog.getByTestId('customizer-price')).toHaveTextContent(/22,00/));
    fireEvent.click(dialog.getByRole('button', { name: /^Añadir al carrito/ }));

    expect(await screen.findByRole('status')).toHaveTextContent('Kombo a tu gusto (Mediano) añadido al carrito.');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(quoteLines).toHaveBeenLastCalledWith([
      {
        productId: 9,
        quantity: 2,
        size: 'MEDIUM',
        choices: [
          { groupId: 10, productId: 6 },
          { groupId: 11, productId: 8 },
        ],
      },
    ]);
    expect(screen.getByTestId('cart-count')).toHaveTextContent('2');
  });

  it('shows the Kombo icon when the product has no picture', async () => {
    getProduct.mockResolvedValue(BURGER);
    renderApp('/products/1');

    fireEvent.error(await screen.findByRole('img', { name: 'Hamburguesa clásica' }));

    expect(screen.queryByRole('img', { name: 'Hamburguesa clásica' })).not.toBeInTheDocument();
  });

  it('shows the 404 page when the product does not exist', async () => {
    getProduct.mockRejectedValue(new ApiError(404, 'Product 99 not found'));
    renderApp('/products/99');

    expect(await screen.findByRole('heading', { name: 'Esta página no está en la carta' })).toBeInTheDocument();
  });

  it('shows an error with a retry button when the server fails', async () => {
    getProduct.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce(BURGER);
    renderApp('/products/1');

    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('heading', { level: 1, name: 'Hamburguesa clásica' })).toBeInTheDocument();
    expect(getProduct).toHaveBeenCalledTimes(2);
  });
});
