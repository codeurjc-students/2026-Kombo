import { describe, expect, it } from 'vitest';
import { validateAmount, validateIngredient } from './ingredientValidation';

const VALID = { name: 'Cebolla', unit: 'g', stock: '500', alertLimit: '100' };

describe('ingredientValidation', () => {
  it('accepts whole numbers from 0 to one million', () => {
    expect(validateAmount('0')).toBeNull();
    expect(validateAmount(' 1000000 ')).toBeNull();
    expect(validateAmount('-1')).not.toBeNull();
    expect(validateAmount('2,5')).not.toBeNull();
    expect(validateAmount('')).not.toBeNull();
    expect(validateAmount('1000001')).not.toBeNull();
  });

  it('accepts a valid ingredient', () => {
    expect(validateIngredient(VALID)).toEqual({});
  });

  it('marks every wrong field', () => {
    const errors = validateIngredient({ name: ' ', unit: 'x'.repeat(21), stock: 'mucho', alertLimit: '-3' });

    expect(Object.keys(errors).sort()).toEqual(['alertLimit', 'name', 'stock', 'unit']);
    expect(validateIngredient({ ...VALID, name: 'x'.repeat(101), unit: '' })).toMatchObject({
      name: 'El nombre tiene como máximo 100 caracteres.',
      unit: 'Escribe la unidad (por ejemplo unidades, g o ml).',
    });
  });
});
