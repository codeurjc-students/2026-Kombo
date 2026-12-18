import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/httpClient';
import { getAdminProduct, getAdminProducts, setProductActive, updateCombo } from '../services/productService';
import { ADMIN, EMPLOYEE, renderApp } from '../test-utils';

vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getAdminProduct: vi.fn(),
  getAdminProducts: vi.fn(),
  setProductActive: vi.fn(),
  updateCombo: vi.fn(),
}));

const BURGER = {
  id: 1,
  name: 'Hamburguesa clásica',
  price: 8.5,
  category: 'Burgers',
  combo: false,
  active: true,
  imageId: 4,
  ingredients: [
    { id: 1, name: 'Pan', unit: 'unidades', quantity: 1 },
    { id: 2, name: 'Queso', unit: 'g', quantity: 20 },
  ],
  choiceGroups: [],
};
const FRIES = { ...BURGER, id: 2, name: 'Patatas', category: 'Sides', active: false, imageId: null, ingredients: [] };
const BURGER_REF = { id: 1, name: 'Hamburguesa clásica' };
const CHICKEN = { id: 6, name: 'Hamburguesa de pollo' };
const DRINK = { id: 5, name: 'Refresco' };

// A group of a kombo as the server returns it
function group(id, name, numberOfChoices, options, defaultProduct, allDrinks = false) {
  return { id, name, numberOfChoices, allDrinks, options, defaultProduct };
}

const KOMBO = {
  ...BURGER,
  id: 3,
  name: 'Kombo clásico',
  category: 'Combos',
  combo: true,
  ingredients: [],
  choiceGroups: [group(30, 'Hamburguesas', 2, [BURGER_REF], BURGER_REF)],
};

// Kombos of the burger as read by the window: in the classic one it is an option of a group with another option (it
// can be removed there); in the family one it is the default product (it cannot)
const CLASSIC = {
  ...KOMBO,
  price: 9.9,
  description: 'Menú',
  choiceGroups: [
    group(31, 'Hamburguesa', 1, [BURGER_REF, CHICKEN], CHICKEN),
    group(32, 'Bebida', 1, [DRINK], DRINK, true),
  ],
};
const FAMILY = {
  ...KOMBO,
  id: 4,
  name: 'Kombo familiar',
  price: 20,
  choiceGroups: [group(33, 'Hamburguesas', 2, [BURGER_REF], BURGER_REF), group(34, 'Bebida', 2, [DRINK], DRINK)],
};

// The burger cannot be deactivated: it is in the active kombos
function burgerInKombos(...kombos) {
  setProductActive.mockRejectedValueOnce(
    new ApiError(409, 'The product is in active combos', {
      products: kombos.map((kombo) => ({ id: kombo.id, name: kombo.name })),
    }),
  );
  getAdminProduct.mockImplementation((id) => Promise.resolve(kombos.find((kombo) => kombo.id === id)));
}

function card(name) {
  return screen.getByRole('article', { name });
}

describe('AdminProductsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getAdminProducts.mockResolvedValue({ content: [BURGER, FRIES, KOMBO], page: { number: 0, totalPages: 1 } });
  });

  it('shows every product and kombo, the deactivated ones in grey', async () => {
    renderApp('/admin/products', { user: ADMIN });

    expect(await screen.findByRole('heading', { name: 'Hamburguesa clásica' })).toBeInTheDocument();
    expect(within(card('Hamburguesa clásica')).getByText('Pan, Queso')).toBeInTheDocument();
    expect(within(card('Hamburguesa clásica')).getByText('Hamburguesas')).toBeInTheDocument();
    expect(within(card('Kombo clásico')).getByText('2 × Hamburguesa clásica')).toBeInTheDocument();
    expect(card('Patatas')).toHaveClass('is-inactive');
    expect(within(card('Patatas')).getByText('Desactivado')).toBeInTheDocument();
    expect(card('Hamburguesa clásica')).not.toHaveClass('is-inactive');
    // Each kind is changed in its own form
    expect(within(card('Hamburguesa clásica')).getByRole('button', { name: 'Modificar Hamburguesa clásica' }))
      .toHaveAttribute('href', '/admin/products/1');
    expect(within(card('Kombo clásico')).getByRole('button', { name: 'Modificar Kombo clásico' }))
      .toHaveAttribute('href', '/admin/combos/3');
    expect(screen.getByRole('button', { name: 'Nuevo producto' })).toHaveAttribute('href', '/admin/products/new');
    expect(screen.getByRole('button', { name: 'Nuevo kombo' })).toHaveAttribute('href', '/admin/combos/new');
  });

  it('deactivates and activates a product', async () => {
    setProductActive
      .mockResolvedValueOnce({ ...KOMBO, active: false })
      .mockResolvedValueOnce({ ...FRIES, active: true });
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Kombo clásico' }));
    expect(await screen.findByText('Kombo clásico ya no sale en la carta.')).toBeInTheDocument();
    expect(card('Kombo clásico')).toHaveClass('is-inactive');
    expect(setProductActive).toHaveBeenCalledWith(3, false);

    fireEvent.click(screen.getByRole('button', { name: 'Activar Patatas' }));
    expect(await screen.findByText('Patatas está de nuevo en la carta.')).toBeInTheDocument();
    expect(card('Patatas')).not.toHaveClass('is-inactive');
    expect(setProductActive).toHaveBeenLastCalledWith(2, true);
  });

  it('lists the active kombos of a product that cannot be deactivated, with a link to change each one', async () => {
    burgerInKombos(CLASSIC, FAMILY);
    const { router } = renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));

    const dialog = within(await screen.findByRole('dialog'));
    expect(dialog.getByRole('heading', { name: 'CONFLICTO' })).toBeInTheDocument();
    expect(await dialog.findByText(/Hamburguesa clásica no se puede desactivar porque está en estos kombos activos/))
      .toBeInTheDocument();
    expect(dialog.getByText('Kombo clásico')).toBeInTheDocument();
    expect(dialog.getByText('Kombo familiar')).toBeInTheDocument();
    expect(dialog.getByRole('button', { name: 'Modificar Kombo familiar' })).toHaveAttribute('href', '/admin/combos/4');
    expect(card('Hamburguesa clásica')).not.toHaveClass('is-inactive');

    // The window closes when a kombo is opened
    fireEvent.click(dialog.getByRole('button', { name: 'Modificar Kombo clásico' }));
    expect(router.state.location.pathname).toBe('/admin/combos/3');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('closes the list of kombos and shows it again when the product is deactivated again', async () => {
    burgerInKombos(CLASSIC);
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    expect(await within(await screen.findByRole('dialog')).findByText(/está en este kombo activo/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Cerrar' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());

    burgerInKombos(CLASSIC);
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    expect(setProductActive).toHaveBeenCalledTimes(2);
  });

  it('removes the product from a kombo with a new price and then deactivates the product', async () => {
    burgerInKombos(CLASSIC);
    updateCombo.mockResolvedValue({
      ...CLASSIC,
      price: 7.5,
      choiceGroups: [group(31, 'Hamburguesa', 1, [CHICKEN], CHICKEN), CLASSIC.choiceGroups[1]],
    });
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    const dialog = within(await screen.findByRole('dialog'));
    expect(await dialog.findByText('Opción de «Hamburguesa»')).toBeInTheDocument();
    const price = dialog.getByLabelText('Precio de Kombo clásico');
    expect(price).toHaveValue('9,90');
    fireEvent.change(price, { target: { value: '7,50' } });
    fireEvent.click(dialog.getByRole('button', { name: 'Quitar Hamburguesa clásica de Kombo clásico' }));

    expect(await dialog.findByText(/ya no está en ningún kombo activo/)).toBeInTheDocument();
    expect(updateCombo).toHaveBeenCalledWith(3, {
      name: 'Kombo clásico',
      price: 7.5,
      description: 'Menú',
      choiceGroups: [
        { name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, optionIds: [6], defaultProductId: 6 },
        { name: 'Bebida', numberOfChoices: 1, allDrinks: true, optionIds: [], defaultProductId: 5 },
      ],
    });
    // The card of the kombo shows its new groups: a single option is shown as the product
    expect(within(card('Kombo clásico')).getByText('1 × Hamburguesa de pollo, 1 × Bebida a elegir')).toBeInTheDocument();

    setProductActive.mockResolvedValueOnce({ ...BURGER, active: false });
    fireEvent.click(dialog.getByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    expect(await screen.findByText('Hamburguesa clásica ya no sale en la carta.')).toBeInTheDocument();
    expect(card('Hamburguesa clásica')).toHaveClass('is-inactive');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  // In the family kombo the burger is the only option of its group: without it the kombo keeps the 2 drinks, so it
  // can be removed too (the group goes away). A kombo is only deactivated when it would keep fewer than 2 products.
  it('removes a product that is the only option of a group, and checks the price', async () => {
    burgerInKombos(CLASSIC, FAMILY);
    updateCombo.mockImplementation((id, request) => Promise.resolve({ ...FAMILY, price: request.price }));
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    const dialog = within(await screen.findByRole('dialog'));
    const family = within(await dialog.findByRole('listitem', { name: 'Kombo familiar' }));
    expect(family.getByText('Única opción de «Hamburguesas»: se quita el grupo')).toBeInTheDocument();

    // A wrong price cannot be saved
    const price = family.getByLabelText('Precio de Kombo familiar');
    fireEvent.change(price, { target: { value: '0' } });
    expect(family.getByText(/Escribe un precio mayor que 0/)).toBeInTheDocument();
    expect(family.getByRole('button', { name: 'Quitar Hamburguesa clásica de Kombo familiar' })).toBeDisabled();

    fireEvent.change(price, { target: { value: '12' } });
    fireEvent.click(family.getByRole('button', { name: 'Quitar Hamburguesa clásica de Kombo familiar' }));
    await waitFor(() => expect(dialog.queryByRole('listitem', { name: 'Kombo familiar' })).not.toBeInTheDocument());
    expect(updateCombo).toHaveBeenCalledWith(4, {
      name: 'Kombo familiar',
      price: 12,
      description: '',
      choiceGroups: [{ name: 'Bebida', numberOfChoices: 2, allDrinks: false, optionIds: [5], defaultProductId: 5 }],
    });
    expect(setProductActive).not.toHaveBeenCalledWith(4, false);
  });

  it('replaces a default product with the first option left', async () => {
    const tuGusto = {
      ...CLASSIC,
      id: 7,
      name: 'Kombo a tu gusto',
      choiceGroups: [group(35, 'Hamburguesa', 1, [BURGER_REF, CHICKEN], BURGER_REF), CLASSIC.choiceGroups[1]],
    };
    burgerInKombos(tuGusto);
    updateCombo.mockResolvedValue(tuGusto);
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    const dialog = within(await screen.findByRole('dialog'));
    expect(
      await dialog.findByText('Predeterminado de «Hamburguesa»: pasa a serlo Hamburguesa de pollo'),
    ).toBeInTheDocument();
    fireEvent.click(dialog.getByRole('button', { name: 'Quitar Hamburguesa clásica de Kombo a tu gusto' }));

    await waitFor(() => expect(updateCombo).toHaveBeenCalled());
    expect(updateCombo.mock.calls[0][1].choiceGroups[0]).toEqual({
      name: 'Hamburguesa',
      numberOfChoices: 1,
      allDrinks: false,
      optionIds: [6],
      defaultProductId: 6,
    });
  });

  it('offers to deactivate a kombo that would keep fewer than 2 products', async () => {
    const small = {
      ...KOMBO,
      id: 8,
      name: 'Kombo pequeño',
      choiceGroups: [group(36, 'Hamburguesa', 1, [BURGER_REF], BURGER_REF), group(37, 'Bebida', 1, [DRINK], DRINK)],
    };
    burgerInKombos(small);
    setProductActive.mockResolvedValueOnce({ ...small, active: false });
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    const row = within(await within(await screen.findByRole('dialog')).findByRole('listitem', { name: 'Kombo pequeño' }));
    expect(row.getByText('Se queda con menos de 2 productos')).toBeInTheDocument();
    expect(row.queryByRole('button', { name: /Quitar/ })).not.toBeInTheDocument();
    expect(row.queryByLabelText('Precio de Kombo pequeño')).not.toBeInTheDocument();

    fireEvent.click(row.getByRole('button', { name: 'Desactivar kombo Kombo pequeño' }));
    await waitFor(() => expect(setProductActive).toHaveBeenLastCalledWith(8, false));
    expect(updateCombo).not.toHaveBeenCalled();
  });

  it('shows an error when a kombo of the window cannot be loaded or changed', async () => {
    burgerInKombos(CLASSIC);
    getAdminProduct.mockRejectedValueOnce(new Error('offline'));
    updateCombo.mockRejectedValue(new Error('offline'));
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    const dialog = within(await screen.findByRole('dialog'));
    fireEvent.click(await dialog.findByRole('button', { name: 'Reintentar' }));
    fireEvent.click(await dialog.findByRole('button', { name: 'Quitar Hamburguesa clásica de Kombo clásico' }));

    expect(await dialog.findByText('No hemos podido cambiar Kombo clásico. Inténtalo de nuevo.')).toBeInTheDocument();
    expect(dialog.getByRole('listitem', { name: 'Kombo clásico' })).toBeInTheDocument();
  });

  it('marks the products without stock and explains that they need stock to be activated', async () => {
    getAdminProducts.mockResolvedValue({
      content: [{ ...BURGER, active: false, outOfStock: true }],
      page: { number: 0, totalPages: 1 },
    });
    setProductActive.mockRejectedValue(
      new ApiError(409, 'The product has ingredients without stock', { ingredients: ['Pan de hamburguesa'] }),
    );
    renderApp('/admin/products', { user: ADMIN });

    expect(await screen.findByText('Sin stock')).toBeInTheDocument();
    expect(within(card('Hamburguesa clásica')).getByText('Sin stock')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Activar Hamburguesa clásica' }));

    expect(
      await screen.findByText(
        'No se puede activar Hamburguesa clásica porque no hay stock de: Pan de hamburguesa. Añádelo en el inventario.',
      ),
    ).toBeInTheDocument();
  });

  it('explains why a kombo with a deactivated product cannot be activated, and other errors', async () => {
    getAdminProducts.mockResolvedValue({
      content: [{ ...KOMBO, active: false }, BURGER],
      page: { number: 0, totalPages: 1 },
    });
    setProductActive
      .mockRejectedValueOnce(
        new ApiError(409, 'The combo includes deactivated products', { products: [{ id: 2, name: 'Patatas' }] }),
      )
      .mockRejectedValueOnce(new Error('offline'));
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Activar Kombo clásico' }));
    // The message is shown in the card of the kombo, so it is seen wherever the card is
    expect(
      await within(card('Kombo clásico')).findByText(
        'No se puede activar Kombo clásico porque incluye productos desactivados (Patatas). Actívalos antes.',
      ),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Desactivar Hamburguesa clásica' }));
    expect(
      await screen.findByText('No hemos podido cambiar Hamburguesa clásica. Inténtalo de nuevo.'),
    ).toBeInTheDocument();
  });

  it('shows an error that can be retried', async () => {
    getAdminProducts.mockRejectedValueOnce(new Error('offline'));
    renderApp('/admin/products', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('heading', { name: 'Patatas' })).toBeInTheDocument();
  });

  it('is only for the administrator', () => {
    renderApp('/admin/products', { user: EMPLOYEE });

    expect(screen.queryByRole('heading', { name: 'Productos' })).not.toBeInTheDocument();
  });
});
