import { apiFetch } from './httpClient';

// Inventory of ingredients of the administrator
const INGREDIENTS_PATH = '/api/v1/admin/ingredients';

// Inventory read by the employees and the administrator
const INVENTORY_PATH = '/api/v1/ingredients';

// A page of the inventory: { content: [{ id, name, unit, stock, alertLimit, lowStock, unitCost }], page }, with the ingredients
// that ran out first, then the ones below their alert limit and then the rest. lowStock: only the ones that ran out
// or are low. Used by the inventory of the employees and by the one of the administrator.
export function getInventoryPage({ page = 0, size = 20, lowStock = false } = {}) {
  const params = new URLSearchParams({ page, size });
  if (lowStock) {
    params.set('lowStock', true);
  }
  return apiFetch(`${INVENTORY_PATH}?${params}`);
}

export function getIngredient(id) {
  return apiFetch(`${INGREDIENTS_PATH}/${id}`);
}

// ingredient: { name, unit, stock, alertLimit, unitCost }
export function createIngredient(ingredient) {
  return apiFetch(INGREDIENTS_PATH, { method: 'POST', body: ingredient });
}

export function updateIngredient(id, ingredient) {
  return apiFetch(`${INGREDIENTS_PATH}/${id}`, { method: 'PUT', body: ingredient });
}

// Only the stock left
export function updateIngredientStock(id, stock) {
  return apiFetch(`${INGREDIENTS_PATH}/${id}`, { method: 'PATCH', body: { stock } });
}

// 409 (ApiError with problem.products and problem.categories) when products or extras use it
export function deleteIngredient(id) {
  return apiFetch(`${INGREDIENTS_PATH}/${id}`, { method: 'DELETE' });
}
