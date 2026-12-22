import { describe, expect, it } from 'vitest';
import { parseCost, validateAmount, validateIngredient } from './ingredientValidation';

const VALID = { name: 'Cebolla', unit: 'g', stock: '500', alertLimit: '100', unitCost: '0,0025' };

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
    expect(validateIngredient({ ...VALID, unitCost: ' 1.5 ' })).toEqual({});
    expect(parseCost(' 0,0025 ')).toBe(0.0025);
  });

  it('marks every wrong field', () => {
    const errors = validateIngredient({ name: ' ', unit: 'x'.repeat(21), stock: 'mucho', alertLimit: '-3', unitCost: '0,00001' });

    expect(Object.keys(errors).sort()).toEqual(['alertLimit', 'name', 'stock', 'unit', 'unitCost']);
    expect(validateIngredient({ ...VALID, name: 'x'.repeat(101), unit: '' })).toMatchObject({
      name: 'El nombre tiene como máximo 100 caracteres.',
      unit: 'Escribe la unidad (por ejemplo unidades, g o ml).',
    });
  });
});
