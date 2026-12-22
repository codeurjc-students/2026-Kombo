import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiFetch } from './httpClient';
import {
  createIngredient,
  deleteIngredient,
  getIngredient,
  getInventoryPage,
  updateIngredient,
  updateIngredientStock,
} from './ingredientService';

vi.mock('./httpClient', () => ({ apiFetch: vi.fn() }));

describe('ingredientService', () => {
  beforeEach(() => {
    apiFetch.mockReset().mockResolvedValue({});
  });

  it('reads the inventory, one page at a time, and an ingredient', async () => {
    await getIngredient(4);
    await getInventoryPage({ page: 2 });
    await getInventoryPage({ lowStock: true });

    expect(apiFetch.mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/admin/ingredients/4',
      // The server sorts the inventory (the ones that need stock first)
      '/api/v1/ingredients?page=2&size=20',
      '/api/v1/ingredients?page=0&size=20&lowStock=true',
    ]);
  });

  it('creates, changes, writes the stock and deletes ingredients', async () => {
    const ingredient = { name: 'Cebolla', unit: 'g', stock: 500, alertLimit: 100, unitCost: 0.0025 };
    await createIngredient(ingredient);
    await updateIngredient(4, ingredient);
    await updateIngredientStock(4, 250);
    await deleteIngredient(4);

    expect(apiFetch.mock.calls).toEqual([
      ['/api/v1/admin/ingredients', { method: 'POST', body: ingredient }],
      ['/api/v1/admin/ingredients/4', { method: 'PUT', body: ingredient }],
      ['/api/v1/admin/ingredients/4', { method: 'PATCH', body: { stock: 250 } }],
      ['/api/v1/admin/ingredients/4', { method: 'DELETE' }],
    ]);
  });
});
