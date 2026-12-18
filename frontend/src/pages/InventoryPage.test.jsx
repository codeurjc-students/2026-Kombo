import { act, fireEvent, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getInventoryPage } from '../services/ingredientService';
import { CUSTOMER, EMPLOYEE, renderApp } from '../test-utils';
import { REFRESH_MS } from './AdminIngredientsPage';

vi.mock('../services/ingredientService', () => ({
  getInventoryPage: vi.fn(),
  getIngredientPage: vi.fn(),
  updateIngredientStock: vi.fn(),
  deleteIngredient: vi.fn(),
}));

const BREAD = { id: 1, name: 'Pan de hamburguesa', unit: 'unidades', stock: 200, alertLimit: 50, lowStock: false };
const BACON = { id: 2, name: 'Bacon', unit: 'lonchas', stock: 40, alertLimit: 50, lowStock: true };
const WATER = { id: 3, name: 'Botella de agua', unit: 'unidades', stock: 0, alertLimit: 30, lowStock: true };

function page(ingredients, number = 0, totalPages = 1) {
  return { content: ingredients, page: { number, totalPages } };
}

describe('InventoryPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('shows the stock of each ingredient with its status, read only', async () => {
    getInventoryPage.mockResolvedValue(page([BACON, WATER, BREAD]));
    renderApp('/inventory', { user: EMPLOYEE });

    expect(await screen.findByRole('heading', { name: 'Inventario' })).toBeInTheDocument();
    const bacon = screen.getByTestId('ingredient-2');
    expect(bacon).toHaveClass('stock-low');
    expect(within(bacon).getByText('Stock bajo')).toBeInTheDocument();
    expect(bacon).toHaveTextContent('40 lonchas');
    expect(screen.getByTestId('ingredient-3')).toHaveClass('stock-out');
    expect(within(screen.getByTestId('ingredient-3')).getByText('Agotado')).toBeInTheDocument();
    expect(within(screen.getByTestId('ingredient-1')).getByText('Correcto')).toBeInTheDocument();
    // Nothing to change: no boxes and no buttons
    expect(screen.queryByRole('spinbutton')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Guardar|Modificar|Eliminar/ })).not.toBeInTheDocument();
  });

  it('reads the inventory again every 30 seconds and loads more pages', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    getInventoryPage
      .mockResolvedValueOnce(page([BREAD], 0, 2))
      .mockResolvedValueOnce(page([WATER], 1, 2))
      .mockResolvedValue(page([{ ...BREAD, stock: 0, lowStock: true }], 0, 2));
    renderApp('/inventory', { user: EMPLOYEE });

    fireEvent.click(await screen.findByRole('button', { name: 'Más resultados' }));
    expect(await screen.findByText('Botella de agua')).toBeInTheDocument();
    expect(getInventoryPage).toHaveBeenLastCalledWith({ page: 1 });

    await act(() => vi.advanceTimersByTimeAsync(REFRESH_MS));

    expect(await within(screen.getByTestId('ingredient-1')).findByText('Agotado')).toBeInTheDocument();
  });

  it('shows an error that can be retried', async () => {
    getInventoryPage.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce(page([BREAD]));
    renderApp('/inventory', { user: EMPLOYEE });

    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Pan de hamburguesa')).toBeInTheDocument();
  });

  it('is not shown to customers', async () => {
    renderApp('/inventory', { user: CUSTOMER });

    expect(await screen.findByRole('heading', { level: 1 })).not.toHaveTextContent('Inventario');
    expect(getInventoryPage).not.toHaveBeenCalled();
  });
});
