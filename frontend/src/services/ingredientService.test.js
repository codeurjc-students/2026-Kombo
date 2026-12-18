import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiFetch } from './httpClient';
import {
  createIngredient,
  deleteIngredient,
  getIngredient,
  getIngredientPage,
  getInventoryPage,
  updateIngredient,
  updateIngredientStock,
} from './ingredientService';

vi.mock('./httpClient', () => ({ apiFetch: vi.fn() }));

describe('ingredientService', () => {
  beforeEach(() => {
    apiFetch.mockReset().mockResolvedValue({});
  });

  it('reads the inventory sorted by name, one page at a time, and an ingredient', async () => {
    await getIngredientPage({ page: 1 });
    await getIngredient(4);
    await getInventoryPage({ page: 2 });

    expect(apiFetch.mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/admin/ingredients?page=1&size=20&sort=name',
      '/api/v1/admin/ingredients/4',
      // The read only inventory of the employees
      '/api/v1/ingredients?page=2&size=20&sort=name',
    ]);
  });

  it('creates, changes, writes the stock and deletes ingredients', async () => {
    const ingredient = { name: 'Cebolla', unit: 'g', stock: 500, alertLimit: 100 };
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
