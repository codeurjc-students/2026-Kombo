import { describe, expect, it } from 'vitest';
import { STOCK_LABELS, stockLevel } from './stock';

describe('stockLevel', () => {
  it('is out with nothing left, low below the alert limit and ok otherwise', () => {
    expect(stockLevel({ stock: 0, lowStock: true })).toBe('out');
    expect(stockLevel({ stock: 0, lowStock: false })).toBe('out');
    expect(stockLevel({ stock: 4, lowStock: true })).toBe('low');
    expect(stockLevel({ stock: 40, lowStock: false })).toBe('ok');
    expect(STOCK_LABELS.low).toBe('Stock bajo');
  });
});
