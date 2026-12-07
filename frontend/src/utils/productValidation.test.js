import { describe, expect, it } from 'vitest';
import { parsePrice, validateCombo, validatePrice, validateProduct } from './productValidation';

const PRODUCT = { name: 'Hamburguesa', price: '6,50', description: '', category: 'Burgers', ingredients: [] };
const GROUP = { name: 'Hamburguesa', numberOfChoices: '2', allDrinks: false, optionIds: ['1'], defaultProductId: '1' };
const COMBO = { name: 'Kombo', price: '8.90', description: '', choiceGroups: [GROUP] };

describe('validateProduct', () => {
  it('accepts a product without ingredients and a price with a comma or a dot', () => {
    expect(validateProduct(PRODUCT)).toEqual({});
    expect(validateProduct({ ...PRODUCT, price: '6.5' })).toEqual({});
    expect(parsePrice(' 6,50 ')).toBe(6.5);
  });

  it('asks for the name, a valid price and the category', () => {
    expect(validateProduct({ ...PRODUCT, name: ' ', price: '0', category: '' })).toEqual({
      name: 'Escribe el nombre.',
      price: 'Escribe un precio mayor que 0, con 2 decimales como máximo (por ejemplo 6,50).',
      category: 'Elige la categoría.',
    });
    expect(validateProduct({ ...PRODUCT, price: '6,555' }).price).toBeDefined();
    expect(validateProduct({ ...PRODUCT, price: 'abc' }).price).toBeDefined();
  });

  it('rejects a name or a description that is too long', () => {
    expect(validateProduct({ ...PRODUCT, name: 'a'.repeat(101), description: 'b'.repeat(256) })).toEqual({
      name: 'El nombre tiene como máximo 100 caracteres.',
      description: 'La descripción tiene como máximo 255 caracteres.',
    });
  });

  it('checks the ingredients: chosen, once each and with a whole quantity', () => {
    const ingredient = (ingredientId, quantity = '1') => ({ ingredientId, quantity });

    expect(validateProduct({ ...PRODUCT, ingredients: [ingredient('')] }).ingredients).toBe(
      'Elige el ingrediente de cada línea o quita la línea.',
    );
    expect(validateProduct({ ...PRODUCT, ingredients: [ingredient('1'), ingredient('1')] }).ingredients).toBe(
      'Cada ingrediente aparece una sola vez.',
    );
    expect(validateProduct({ ...PRODUCT, ingredients: [ingredient('1', '1.5')] }).ingredients).toBe(
      'La cantidad de cada ingrediente es un número entero de 1 a 10000.',
    );
    expect(validateProduct({ ...PRODUCT, ingredients: [ingredient('1', '150')] })).toEqual({});
  });
});

describe('validateCombo', () => {
  it('accepts a kombo with 2 products, also in a single group with a single option', () => {
    expect(validateCombo(COMBO)).toEqual({});
    expect(
      validateCombo({ ...COMBO, choiceGroups: [{ ...GROUP, numberOfChoices: '1', allDrinks: true, optionIds: [] }, { ...GROUP, numberOfChoices: '1' }] }),
    ).toEqual({});
  });

  it('asks for at least one group and 2 products in total', () => {
    expect(validateCombo({ ...COMBO, choiceGroups: [] }).choiceGroups).toBe('Añade al menos un grupo de elección.');
    expect(validateCombo({ ...COMBO, choiceGroups: [{ ...GROUP, numberOfChoices: '1' }] }).choiceGroups).toMatch(
      /^Un kombo tiene al menos 2 productos/,
    );
  });

  it('checks each group: name, number of products, options and default product', () => {
    const errorOf = (group) => validateCombo({ ...COMBO, choiceGroups: [GROUP, group] }).choiceGroups;

    expect(errorOf({ ...GROUP, name: ' ' })).toBe('Grupo 2: escribe un nombre de 50 caracteres como máximo.');
    expect(errorOf({ ...GROUP, numberOfChoices: '6' })).toBe('Grupo 2: el número de productos es un número entero de 1 a 5.');
    expect(errorOf({ ...GROUP, optionIds: [] })).toBe('Grupo 2: marca al menos un producto o «Todas las bebidas».');
    expect(errorOf({ ...GROUP, defaultProductId: '9' })).toBe('Grupo 2: elige el producto predeterminado entre sus opciones.');
    expect(errorOf({ ...GROUP, allDrinks: true, optionIds: [], defaultProductId: '' })).toBe(
      'Grupo 2: elige el producto predeterminado entre sus opciones.',
    );
  });
});

describe('validatePrice', () => {
  it('accepts a price greater than 0 with at most 2 decimals', () => {
    expect(validatePrice('7,50')).toBeNull();
    expect(validatePrice(' 12 ')).toBeNull();
    expect(validatePrice('0')).toMatch(/mayor que 0/);
    expect(validatePrice('7,505')).toMatch(/2 decimales/);
    expect(validatePrice('')).not.toBeNull();
  });
});
