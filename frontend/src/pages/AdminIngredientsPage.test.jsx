import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../services/httpClient';
import { deleteIngredient, getInventoryPage, updateIngredientStock } from '../services/ingredientService';
import { ADMIN, renderApp } from '../test-utils';
import { REFRESH_MS } from './AdminIngredientsPage';

vi.mock('../services/ingredientService', () => ({
  getInventoryPage: vi.fn(),
  updateIngredientStock: vi.fn(),
  deleteIngredient: vi.fn(),
}));

const BREAD = { id: 1, name: 'Pan de hamburguesa', unit: 'unidades', stock: 200, alertLimit: 50, lowStock: false };
const BACON = { id: 2, name: 'Bacon', unit: 'lonchas', stock: 40, alertLimit: 50, lowStock: true };
const LETTUCE = { id: 3, name: 'Lechuga', unit: 'g', stock: 0, alertLimit: 1000, lowStock: true };

function page(ingredients, number = 0, totalPages = 1) {
  return { content: ingredients, page: { number, totalPages } };
}

describe('AdminIngredientsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('lists the ingredients with the button to add one, low stock in orange and out of stock in red', async () => {
    getInventoryPage.mockResolvedValue(page([BACON, BREAD, LETTUCE]));
    renderApp('/admin/ingredients', { user: ADMIN });

    expect(await screen.findByText('Bacon')).toHaveClass('stock-low-name');
    expect(screen.getByTestId('ingredient-2')).toHaveClass('stock-low');
    expect(within(screen.getByTestId('ingredient-2')).getByText('Stock bajo')).toBeInTheDocument();
    expect(screen.getByText('Lechuga')).toHaveClass('text-danger');
    expect(screen.getByTestId('ingredient-3')).toHaveClass('stock-out');
    expect(within(screen.getByTestId('ingredient-3')).getByText('Agotado')).toBeInTheDocument();
    expect(screen.getByTestId('ingredient-1')).not.toHaveClass('stock-low');
    expect(screen.getByTestId('ingredient-1')).not.toHaveClass('stock-out');
    expect(screen.getByLabelText('Stock restante de Pan de hamburguesa')).toHaveValue(200);
    expect(screen.getByRole('button', { name: 'Añadir ingrediente' })).toHaveAttribute(
      'href',
      '/admin/ingredients/new',
    );
    expect(screen.getByRole('button', { name: 'Modificar Bacon' })).toHaveAttribute('href', '/admin/ingredients/2');
    expect(screen.getByRole('button', { name: 'Eliminar Bacon' })).toBeInTheDocument();
  });

  it('saves the stock written by the administrator and checks it first', async () => {
    getInventoryPage.mockResolvedValue(page([BACON]));
    updateIngredientStock.mockResolvedValue({ ...BACON, stock: 120, lowStock: false });
    renderApp('/admin/ingredients', { user: ADMIN });

    const input = await screen.findByLabelText('Stock restante de Bacon');
    const save = screen.getByRole('button', { name: 'Guardar' });
    expect(save).toBeDisabled();

    fireEvent.change(input, { target: { value: '-4' } });
    fireEvent.click(save);
    expect(await screen.findByText(/Escribe un número entero/)).toBeInTheDocument();
    expect(updateIngredientStock).not.toHaveBeenCalled();

    fireEvent.change(input, { target: { value: '120' } });
    fireEvent.click(save);

    expect(await screen.findByText('Stock de Bacon actualizado: 120 lonchas.')).toBeInTheDocument();
    expect(updateIngredientStock).toHaveBeenCalledWith(2, 120);
    expect(screen.getByTestId('ingredient-2')).not.toHaveClass('stock-low');
    expect(input).toHaveValue(120);
  });

  it('reads the stock again every 30 seconds, so it follows the orders', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    getInventoryPage.mockResolvedValueOnce(page([BREAD])).mockResolvedValue(page([{ ...BREAD, stock: 0, lowStock: true }]));
    renderApp('/admin/ingredients', { user: ADMIN });
    expect(await screen.findByLabelText('Stock restante de Pan de hamburguesa')).toHaveValue(200);

    await act(() => vi.advanceTimersByTimeAsync(REFRESH_MS));

    expect(await screen.findByText('Agotado')).toBeInTheDocument();
    expect(screen.getByTestId('ingredient-1')).toHaveClass('stock-out');
    expect(screen.getByLabelText('Stock restante de Pan de hamburguesa')).toHaveValue(0);
  });

  it('deletes an ingredient after the confirmation, and explains why one in use cannot be deleted', async () => {
    getInventoryPage.mockResolvedValueOnce(page([BACON, BREAD])).mockResolvedValue(page([BREAD]));
    deleteIngredient
      .mockRejectedValueOnce(
        new ApiError(409, 'In use', { products: [{ id: 1, name: 'Hamburguesa clásica' }], categories: ['Burgers'] }),
      )
      .mockResolvedValue(null);
    renderApp('/admin/ingredients', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar Pan de hamburguesa' }));
    fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Sí, eliminar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent(
      'No se puede eliminar porque lo usan: Hamburguesa clásica, extra de hamburguesas.',
    );
    fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cerrar' }));

    fireEvent.click(screen.getByRole('button', { name: 'Eliminar Bacon' }));
    fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Sí, eliminar' }));

    expect(await screen.findByText('Se ha eliminado Bacon.')).toBeInTheDocument();
    expect(deleteIngredient).toHaveBeenLastCalledWith(2);
    expect(screen.queryByLabelText('Stock restante de Bacon')).not.toBeInTheDocument();
  });

  it('shows the ingredients that need stock first and filters them with the switch', async () => {
    getInventoryPage.mockImplementation(({ lowStock }) =>
      Promise.resolve(page(lowStock ? [LETTUCE, BACON] : [LETTUCE, BACON, BREAD])),
    );
    renderApp('/admin/ingredients', { user: ADMIN });

    expect(await screen.findByText('Pan de hamburguesa')).toBeInTheDocument();
    expect(getInventoryPage).toHaveBeenLastCalledWith({ page: 0, lowStock: false });
    expect(screen.getAllByTestId(/^ingredient-/).map((row) => row.dataset.testid)).toEqual([
      'ingredient-3',
      'ingredient-2',
      'ingredient-1',
    ]);

    fireEvent.click(screen.getByRole('switch', { name: 'Ver solo los agotados y con stock bajo' }));

    await waitFor(() => expect(screen.queryByText('Pan de hamburguesa')).not.toBeInTheDocument());
    expect(screen.getByText('Bacon')).toBeInTheDocument();
    expect(getInventoryPage).toHaveBeenLastCalledWith({ page: 0, lowStock: true });
  });

  it('says so when no ingredient needs stock', async () => {
    getInventoryPage.mockImplementation(({ lowStock }) => Promise.resolve(page(lowStock ? [] : [BREAD])));
    renderApp('/admin/ingredients', { user: ADMIN });
    await screen.findByText('Pan de hamburguesa');

    fireEvent.click(screen.getByRole('switch', { name: 'Ver solo los agotados y con stock bajo' }));

    expect(await screen.findByText('Ningún ingrediente está agotado ni por debajo de su umbral.')).toBeInTheDocument();
  });

  it('shows an error that can be retried', async () => {
    getInventoryPage.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce(page([BREAD]));
    renderApp('/admin/ingredients', { user: ADMIN });

    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Pan de hamburguesa')).toBeInTheDocument();
  });
});
