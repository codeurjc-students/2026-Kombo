// Validation of the forms of products and kombos of the administrator. Each function returns an object with a
// message (in Spanish) for each wrong field; an empty object means the form is valid. The server validates again.

// Same limits as the server (ProductRequestDTO and ComboRequestDTO)
const MAX_NAME = 100;
const MAX_DESCRIPTION = 255;
const MAX_PRICE = 99999.99;
const PRICE = /^\d{1,5}([.,]\d{1,2})?$/;
const MAX_INGREDIENT_QUANTITY = 10000;
const MAX_GROUP_NAME = 50;
const MAX_CHOICES = 5;
const MIN_OPTIONS = 1;
const MAX_UNITS = 10;

// The price is written with a dot or a comma (6,50) and sent as a number
export function parsePrice(text) {
  return Number(text.trim().replace(',', '.'));
}

// Message for a wrong price (written as text), or null when it is valid
export function validatePrice(text) {
  const price = text.trim();
  if (!PRICE.test(price) || parsePrice(price) <= 0 || parsePrice(price) > MAX_PRICE) {
    return 'Escribe un precio mayor que 0, con 2 decimales como máximo (por ejemplo 6,50).';
  }
  return null;
}

// Message for a wrong supplement (written as text), which can be 0, or null when it is valid
export function validateSupplement(text) {
  const price = text.trim();
  if (!PRICE.test(price) || parsePrice(price) > MAX_PRICE) {
    return 'Escribe un precio de 0 o más, con 2 decimales como máximo (por ejemplo 0,50).';
  }
  return null;
}

function validateCommon(form) {
  const errors = {};
  const name = form.name.trim();
  if (!name) {
    errors.name = 'Escribe el nombre.';
  } else if (name.length > MAX_NAME) {
    errors.name = `El nombre tiene como máximo ${MAX_NAME} caracteres.`;
  }
  const priceError = validatePrice(form.price);
  if (priceError) {
    errors.price = priceError;
  }
  if (form.description.trim().length > MAX_DESCRIPTION) {
    errors.description = `La descripción tiene como máximo ${MAX_DESCRIPTION} caracteres.`;
  }
  return errors;
}

function isWholeNumber(value, max) {
  const number = Number(value);
  return Number.isInteger(number) && number >= 1 && number <= max;
}

// form: { name, price, description, category, ingredients: [{ ingredientId, quantity }] } (values as text)
export function validateProduct(form) {
  const errors = validateCommon(form);
  if (!form.category) {
    errors.category = 'Elige la categoría.';
  }
  const ids = form.ingredients.map((item) => item.ingredientId);
  if (ids.some((id) => !id)) {
    errors.ingredients = 'Elige el ingrediente de cada línea o quita la línea.';
  } else if (new Set(ids).size !== ids.length) {
    errors.ingredients = 'Cada ingrediente aparece una sola vez.';
  } else if (form.ingredients.some((item) => !isWholeNumber(item.quantity, MAX_INGREDIENT_QUANTITY))) {
    errors.ingredients = `La cantidad de cada ingrediente es un número entero de 1 a ${MAX_INGREDIENT_QUANTITY}.`;
  }
  const groupError = (form.ingredientGroups ?? []).map(validateIngredientGroup).find(Boolean);
  if (groupError) {
    errors.ingredientGroups = groupError;
  }
  return errors;
}

// Message for a wrong group of ingredients, or null. group: { name, includedUnits, maxUnits, extraPrice, quantity,
// optionIds, defaultIngredientId } (values as text)
function validateIngredientGroup(group, index) {
  const which = `Grupo de ingredientes ${index + 1}`;
  const name = group.name.trim();
  const included = Number(group.includedUnits);
  if (!name || name.length > MAX_GROUP_NAME) {
    return `${which}: escribe un nombre de ${MAX_GROUP_NAME} caracteres como máximo.`;
  }
  if (!Number.isInteger(included) || included < 0 || included > MAX_UNITS) {
    return `${which}: las unidades incluidas son un número entero de 0 a ${MAX_UNITS}.`;
  }
  if (!isWholeNumber(group.maxUnits, MAX_UNITS) || Number(group.maxUnits) < included) {
    return `${which}: el máximo de unidades es un número entero de 1 a ${MAX_UNITS}, no menor que las incluidas.`;
  }
  if (validateSupplement(group.extraPrice)) {
    return `${which}: ${validateSupplement(group.extraPrice)}`;
  }
  if (!isWholeNumber(group.quantity, MAX_INGREDIENT_QUANTITY)) {
    return `${which}: la cantidad de cada unidad es un número entero de 1 a ${MAX_INGREDIENT_QUANTITY}.`;
  }
  if (group.optionIds.length < MIN_OPTIONS) {
    return `${which}: marca al menos un ingrediente.`;
  }
  if (!group.optionIds.includes(group.defaultIngredientId)) {
    return `${which}: elige el ingrediente predeterminado entre sus opciones.`;
  }
  return null;
}

// Message for the first wrong extra of a category, or null. extras: [{ ingredientId, quantity, price, maxUnits }]
// (values as text)
export function validateExtras(extras) {
  const ids = extras.map((extra) => extra.ingredientId);
  if (ids.some((id) => !id)) {
    return 'Elige el ingrediente de cada extra o quita la línea.';
  }
  if (new Set(ids).size !== ids.length) {
    return 'Cada ingrediente aparece una sola vez.';
  }
  for (const extra of extras) {
    if (!isWholeNumber(extra.quantity, MAX_INGREDIENT_QUANTITY)) {
      return `La cantidad de cada extra es un número entero de 1 a ${MAX_INGREDIENT_QUANTITY}.`;
    }
    if (validateSupplement(extra.price)) {
      return validateSupplement(extra.price);
    }
    if (!isWholeNumber(extra.maxUnits, MAX_UNITS)) {
      return `El máximo de unidades de cada extra es un número entero de 1 a ${MAX_UNITS}.`;
    }
  }
  return null;
}

// Message for the first wrong group, or null. group: { name, numberOfChoices, allDrinks, optionIds, defaultProductId }
function validateChoiceGroup(group, index) {
  const which = `Grupo ${index + 1}`;
  const name = group.name.trim();
  if (!name || name.length > MAX_GROUP_NAME) {
    return `${which}: escribe un nombre de ${MAX_GROUP_NAME} caracteres como máximo.`;
  }
  if (!isWholeNumber(group.numberOfChoices, MAX_CHOICES)) {
    return `${which}: el número de productos es un número entero de 1 a ${MAX_CHOICES}.`;
  }
  if (!group.allDrinks && group.optionIds.length < MIN_OPTIONS) {
    return `${which}: marca al menos un producto o «Todas las bebidas».`;
  }
  if (!group.defaultProductId || (!group.allDrinks && !group.optionIds.includes(group.defaultProductId))) {
    return `${which}: elige el producto predeterminado entre sus opciones.`;
  }
  return null;
}

// form: { name, price, description, choiceGroups: [...] } (values as text). A kombo has at least one group and at
// least 2 products: the ones chosen in all its groups.
export function validateCombo(form) {
  const errors = validateCommon(form);
  const groups = form.choiceGroups;
  const units = groups.reduce((total, group) => total + (Number(group.numberOfChoices) || 0), 0);
  const groupError = groups.map(validateChoiceGroup).find(Boolean);
  if (groups.length === 0) {
    errors.choiceGroups = 'Añade al menos un grupo de elección.';
  } else if (groupError) {
    errors.choiceGroups = groupError;
  } else if (units < 2) {
    errors.choiceGroups = 'Un kombo tiene al menos 2 productos: sube los productos de un grupo o añade otro grupo.';
  }
  return errors;
}
