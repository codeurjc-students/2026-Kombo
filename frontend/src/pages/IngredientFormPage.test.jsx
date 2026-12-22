import { fireEvent, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/httpClient';
import {
  createIngredient,
  getIngredient,
  getInventoryPage,
  updateIngredient,
} from '../services/ingredientService';
import { ADMIN, renderApp } from '../test-utils';

vi.mock('../services/ingredientService', () => ({
  createIngredient: vi.fn(),
  getIngredient: vi.fn(),
  getInventoryPage: vi.fn(),
  updateIngredient: vi.fn(),
  updateIngredientStock: vi.fn(),
  deleteIngredient: vi.fn(),
}));

const BACON = { id: 2, name: 'Bacon', unit: 'lonchas', stock: 40, alertLimit: 50, lowStock: true, unitCost: 0.18 };

describe('IngredientFormPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getInventoryPage.mockResolvedValue({ content: [], page: { number: 0, totalPages: 1 } });
  });

  it('adds an ingredient and goes back to the inventory', async () => {
    createIngredient.mockResolvedValue({ ...BACON, id: 9, name: 'Cebolla' });
    const { router } = renderApp('/admin/ingredients/new', { user: ADMIN });

    fireEvent.change(await screen.findByLabelText('Nombre'), { target: { value: ' Cebolla ' } });
    fireEvent.change(screen.getByLabelText('Unidad'), { target: { value: 'g' } });
    fireEvent.change(screen.getByLabelText('Stock restante'), { target: { value: '500' } });
    fireEvent.change(screen.getByLabelText('Umbral de alerta'), { target: { value: '100' } });
    fireEvent.change(screen.getByLabelText('Coste por unidad (€)'), { target: { value: '0,0025' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir ingrediente' }));

    expect(await screen.findByText('Se ha añadido Cebolla al inventario.')).toBeInTheDocument();
    expect(createIngredient).toHaveBeenCalledWith({
      name: 'Cebolla', unit: 'g', stock: 500, alertLimit: 100, unitCost: 0.0025,
    });
    expect(router.state.location.pathname).toBe('/admin/ingredients');
  });

  it('does not send a wrong form', async () => {
    renderApp('/admin/ingredients/new', { user: ADMIN });

    fireEvent.change(await screen.findByLabelText('Stock restante'), { target: { value: '' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir ingrediente' }));

    expect(await screen.findByText('Escribe el nombre.')).toBeInTheDocument();
    expect(screen.getByText(/Escribe un número entero/)).toBeInTheDocument();
    expect(createIngredient).not.toHaveBeenCalled();
  });

  it('changes an ingredient with its current data', async () => {
    getIngredient.mockResolvedValue(BACON);
    updateIngredient.mockResolvedValue({ ...BACON, alertLimit: 20 });
    renderApp('/admin/ingredients/2', { user: ADMIN });

    expect(await screen.findByLabelText('Nombre')).toHaveValue('Bacon');
    expect(screen.getByLabelText('Coste por unidad (€)')).toHaveValue('0,18');
    fireEvent.change(screen.getByLabelText('Umbral de alerta'), { target: { value: '20' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Se ha modificado Bacon.')).toBeInTheDocument();
    expect(getIngredient).toHaveBeenCalledWith('2');
    expect(updateIngredient).toHaveBeenCalledWith('2', {
      name: 'Bacon', unit: 'lonchas', stock: 40, alertLimit: 20, unitCost: 0.18,
    });
  });

  it('shows the not found page for an ingredient that does not exist', async () => {
    getIngredient.mockRejectedValue(new ApiError(404, 'Not found'));
    renderApp('/admin/ingredients/99', { user: ADMIN });

    expect(await screen.findByText('Esta página no está en la carta')).toBeInTheDocument();
  });

  it('shows the error of the server when saving fails', async () => {
    createIngredient.mockRejectedValue(new Error('offline'));
    renderApp('/admin/ingredients/new', { user: ADMIN });

    fireEvent.change(await screen.findByLabelText('Nombre'), { target: { value: 'Cebolla' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir ingrediente' }));

    expect(await screen.findByText('No hemos podido guardar el ingrediente. Inténtalo de nuevo.')).toBeInTheDocument();
  });
});
