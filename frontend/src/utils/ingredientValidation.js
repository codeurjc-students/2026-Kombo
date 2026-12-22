// Validation of the inventory of the administrator. Each function returns an object with a message (in Spanish)
// for each wrong field; an empty object means the form is valid. The server validates again.

// Same limits as the server (IngredientRequestDTO and IngredientStockDTO)
const MAX_NAME = 100;
const MAX_UNIT = 20;
export const MAX_AMOUNT = 1000000;
const WHOLE_NUMBER = /^\d+$/;
// Up to 4 decimals (a gram costs less than a cent), with a comma or a point
const COST = /^\d{1,4}([.,]\d{1,4})?$/;

// Message for a wrong amount (stock or alert limit, written as text), or null when it is valid
export function validateAmount(text) {
  const amount = String(text).trim();
  if (!WHOLE_NUMBER.test(amount) || Number(amount) > MAX_AMOUNT) {
    return `Escribe un número entero entre 0 y ${MAX_AMOUNT.toLocaleString('es-ES')}.`;
  }
  return null;
}

// "0,0025" -> 0.0025
export function parseCost(text) {
  return Number(text.trim().replace(',', '.'));
}

export function validateIngredient(form) {
  const errors = {};
  const name = form.name.trim();
  if (!name) {
    errors.name = 'Escribe el nombre.';
  } else if (name.length > MAX_NAME) {
    errors.name = `El nombre tiene como máximo ${MAX_NAME} caracteres.`;
  }
  const unit = form.unit.trim();
  if (!unit) {
    errors.unit = 'Escribe la unidad (por ejemplo unidades, g o ml).';
  } else if (unit.length > MAX_UNIT) {
    errors.unit = `La unidad tiene como máximo ${MAX_UNIT} caracteres.`;
  }
  const stockError = validateAmount(form.stock);
  if (stockError) {
    errors.stock = stockError;
  }
  const alertError = validateAmount(form.alertLimit);
  if (alertError) {
    errors.alertLimit = alertError;
  }
  if (!COST.test(form.unitCost.trim())) {
    errors.unitCost = 'Escribe un coste entre 0 y 9999,9999, con 4 decimales como máximo.';
  }
  return errors;
}
