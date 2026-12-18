// Level of the stock of an ingredient, shared by the inventory of the administrator and the one of the employees:
// 'out' when nothing is left, 'low' when the stock is below the alert limit, 'ok' otherwise
export function stockLevel(ingredient) {
  if (ingredient.stock === 0) {
    return 'out';
  }
  return ingredient.lowStock ? 'low' : 'ok';
}

// Text of each level, as shown to the user
export const STOCK_LABELS = { out: 'Agotado', low: 'Stock bajo', ok: 'Correcto' };

// Low stock: a soft orange shade; out of stock: red
export const STOCK_ROW_CLASS = { out: 'stock-out', low: 'stock-low', ok: undefined };
export const STOCK_NAME_CLASS = { out: 'text-danger fw-semibold', low: 'stock-low-name fw-semibold', ok: undefined };
