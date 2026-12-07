import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/httpClient';
import { createCombo, getAdminProduct, getAdminProducts, updateCombo } from '../services/productService';
import { ADMIN, renderApp } from '../test-utils';

vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  createCombo: vi.fn(),
  getAdminProduct: vi.fn(),
  getAdminProducts: vi.fn(),
  getIngredients: vi.fn().mockResolvedValue([]),
  updateCombo: vi.fn(),
  uploadProductImage: vi.fn(),
}));

const BURGER = { id: 1, name: 'Hamburguesa', price: 6.5, category: 'Burgers', combo: false, active: true };
const DRINK = { id: 2, name: 'Refresco', price: 2, category: 'Drinks', combo: false, active: true };
const CHICKEN = { id: 3, name: 'Pollo crujiente', price: 6, category: 'Burgers', combo: false, active: true };
const FRIES = { id: 4, name: 'Patatas', price: 2.5, category: 'Sides', combo: false, active: true };

// A kombo as returned by the server: a burger to choose and every drink
const KOMBO = {
  id: 7,
  name: 'Kombo clásico',
  price: 9.9,
  description: '',
  category: 'Combos',
  combo: true,
  active: false,
  imageId: 3,
  ingredients: [],
  choiceGroups: [
    { id: 10, name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, options: [BURGER, CHICKEN], defaultProduct: CHICKEN },
    { id: 11, name: 'Bebida', numberOfChoices: 1, allDrinks: true, options: [DRINK], defaultProduct: DRINK },
  ],
};

function type(label, value) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
}

function options(number) {
  return within(screen.getByRole('group', { name: `Opciones del grupo ${number}` }));
}

describe('ComboFormPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getAdminProducts.mockImplementation(({ combo }) =>
      Promise.resolve({
        content: combo === false ? [BURGER, DRINK, CHICKEN, FRIES] : [],
        page: { number: 0, totalPages: 1 },
      }),
    );
  });

  it('starts a new kombo with the groups Hamburguesa, Acompañamiento and Bebida, and creates it', async () => {
    createCombo.mockResolvedValue({ ...KOMBO, name: 'Kombo doble' });
    const { router } = renderApp('/admin/combos/new', { user: ADMIN });

    await screen.findByLabelText('Nombre');
    // Only the active products that are not kombos are offered
    expect(getAdminProducts).toHaveBeenCalledWith({ active: true, combo: false, size: 100 });
    expect(screen.getByLabelText('Nombre del grupo 1')).toHaveValue('Hamburguesa');
    expect(screen.getByLabelText('Nombre del grupo 2')).toHaveValue('Acompañamiento');
    expect(screen.getByLabelText('Nombre del grupo 3')).toHaveValue('Bebida');
    expect(screen.getAllByLabelText(/Todas las bebidas/)[2]).toBeChecked();
    // There is no section of fixed products
    expect(screen.queryByRole('button', { name: 'Añadir producto' })).not.toBeInTheDocument();

    type('Nombre', 'Kombo doble');
    type('Precio', '12');
    // The search box filters the products of the list, without accents or upper case
    type('Buscar productos del grupo 1', 'hamburguésa');
    expect(options(1).queryByLabelText('Refresco')).not.toBeInTheDocument();
    fireEvent.click(options(1).getByLabelText('Hamburguesa'));
    type('Buscar productos del grupo 1', '');
    fireEvent.click(options(1).getByLabelText('Pollo crujiente'));
    // The first product checked is the default one until another one is chosen
    expect(screen.getByLabelText('Predeterminado del grupo 1')).toHaveValue('1');
    type('Productos del grupo 1', '2');
    // A group with a single option works as a fixed product
    fireEvent.click(options(2).getByLabelText('Patatas'));
    expect(within(screen.getByLabelText('Predeterminado del grupo 3')).getAllByRole('option').map((o) => o.textContent))
      .toEqual(['Elige el producto predeterminado', 'Refresco']);
    type('Predeterminado del grupo 3', '2');
    // 2 × 6,50 + 2,50 + 2,00
    expect(screen.getByText(/17,50/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText('Kombo doble se ha guardado.')).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/admin/products');
    expect(createCombo).toHaveBeenCalledWith({
      name: 'Kombo doble',
      price: 12,
      description: '',
      choiceGroups: [
        { name: 'Hamburguesa', numberOfChoices: 2, allDrinks: false, optionIds: [1, 3], defaultProductId: 1 },
        { name: 'Acompañamiento', numberOfChoices: 1, allDrinks: false, optionIds: [4], defaultProductId: 4 },
        { name: 'Bebida', numberOfChoices: 1, allDrinks: true, optionIds: [], defaultProductId: 2 },
      ],
    });
  });

  it('removes and adds groups, and checks them without calling the server', async () => {
    createCombo.mockRejectedValue(new Error('offline'));
    renderApp('/admin/combos/new', { user: ADMIN });

    await screen.findByLabelText('Nombre');
    type('Nombre', 'Kombo');
    type('Precio', '5');
    fireEvent.click(screen.getByRole('button', { name: 'Quitar el grupo 3' }));
    fireEvent.click(screen.getByRole('button', { name: 'Quitar el grupo 2' }));
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(screen.getByText('Grupo 1: marca al menos un producto o «Todas las bebidas».')).toBeInTheDocument();

    fireEvent.click(options(1).getByLabelText('Hamburguesa'));
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(screen.getByText(/sube los productos de un grupo o añade otro grupo/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Quitar el grupo 1' }));
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(screen.getByText('Añade al menos un grupo de elección.')).toBeInTheDocument();
    expect(createCombo).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Añadir grupo de elección' }));
    type('Nombre del grupo 1', 'Bebidas');
    type('Productos del grupo 1', '2');
    fireEvent.click(screen.getByLabelText(/Todas las bebidas/));
    type('Predeterminado del grupo 1', '2');
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('No hemos podido guardar. Inténtalo de nuevo.')).toBeInTheDocument();
  });

  it('changes a kombo, starting with its groups, and says when it is deactivated', async () => {
    getAdminProduct.mockResolvedValue(KOMBO);
    updateCombo.mockResolvedValue(KOMBO);
    renderApp('/admin/combos/7', { user: ADMIN });

    expect(await screen.findByRole('heading', { name: 'Modificar Kombo clásico' })).toBeInTheDocument();
    expect(screen.getByText('Este kombo está desactivado: no sale en la carta.')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Foto de Kombo clásico' })).toHaveAttribute(
      'src',
      '/api/v1/admin/products/7/image?v=3',
    );
    expect(screen.getByLabelText('Nombre del grupo 1')).toHaveValue('Hamburguesa');
    expect(screen.getByLabelText('Predeterminado del grupo 1')).toHaveValue('3');
    expect(options(1).getByLabelText('Hamburguesa')).toBeChecked();
    // Unchecking the default product chooses another option as the default
    fireEvent.click(options(1).getByLabelText('Pollo crujiente'));
    expect(screen.getByLabelText('Predeterminado del grupo 1')).toHaveValue('1');
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText('Kombo clásico se ha guardado.')).toBeInTheDocument();
    expect(updateCombo).toHaveBeenCalledWith(7, {
      name: 'Kombo clásico',
      price: 9.9,
      description: '',
      choiceGroups: [
        { name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, optionIds: [1], defaultProductId: 1 },
        { name: 'Bebida', numberOfChoices: 1, allDrinks: true, optionIds: [], defaultProductId: 2 },
      ],
    });
  });

  it('sends a product that is not a kombo to its own form', async () => {
    getAdminProduct.mockResolvedValue({ ...BURGER, category: 'Burgers', ingredients: [], choiceGroups: [] });
    const { router } = renderApp('/admin/combos/1', { user: ADMIN });

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products/1'));
    expect(await screen.findByLabelText('Categoría')).toHaveValue('Burgers');
  });

  it('shows the 404 page for a kombo that does not exist', async () => {
    getAdminProduct.mockRejectedValue(new ApiError(404, 'Product 99 not found'));
    renderApp('/admin/combos/99', { user: ADMIN });

    expect(await screen.findByRole('heading', { name: 'Esta página no está en la carta' })).toBeInTheDocument();
  });
});
