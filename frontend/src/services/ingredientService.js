import { apiFetch } from './httpClient';

// Inventory of ingredients of the administrator
const INGREDIENTS_PATH = '/api/v1/admin/ingredients';

// Inventory of the employees (also the administrator): read only
const INVENTORY_PATH = '/api/v1/ingredients';

// A page of the inventory of the employees, sorted by name (same format as getIngredientPage)
export function getInventoryPage({ page = 0, size = 20 } = {}) {
  return apiFetch(`${INVENTORY_PATH}?${new URLSearchParams({ page, size, sort: 'name' })}`);
}

// A page of ingredients sorted by name: { content: [{ id, name, unit, stock, alertLimit, lowStock }], page }
export function getIngredientPage({ page = 0, size = 20 } = {}) {
  return apiFetch(`${INGREDIENTS_PATH}?${new URLSearchParams({ page, size, sort: 'name' })}`);
}

export function getIngredient(id) {
  return apiFetch(`${INGREDIENTS_PATH}/${id}`);
}

// ingredient: { name, unit, stock, alertLimit }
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
