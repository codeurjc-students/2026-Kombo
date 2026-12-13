import { describe, expect, it } from 'vitest';
import { formatMinutes, formatTime, lineDetailsText, minutesSince, normalizeForSearch, orderLinesSummary } from './format';

describe('format', () => {
  const now = new Date('2026-11-21T12:00:00');

  it('counts the whole minutes since a date', () => {
    expect(minutesSince('2026-11-21T11:59:40', now)).toBe(0);
    expect(minutesSince('2026-11-21T11:48:00', now)).toBe(12);
    expect(minutesSince('2026-11-21T12:05:00', now)).toBe(0);
  });

  it('writes the minutes in words', () => {
    expect(formatMinutes(0)).toBe('0 min');
    expect(formatMinutes(12)).toBe('12 min');
    expect(formatMinutes(60)).toBe('1 h');
    expect(formatMinutes(65)).toBe('1 h 5 min');
  });

  it('writes the time of a date', () => {
    expect(formatTime('2026-11-21T09:05:00')).toBe('9:05');
  });

  it('removes the accents and the upper case of a text to search it', () => {
    expect(normalizeForSearch(' Jamón SERRANO ')).toBe('jamon serrano');
    expect(normalizeForSearch('Pingüino')).toBe('pinguino');
  });
});

describe('lineDetailsText and orderLinesSummary', () => {
  const kombo = {
    quantity: 1,
    productName: 'Kombo a tu gusto',
    size: 'LARGE',
    choices: [
      { groupId: 10, groupName: 'Hamburguesa', productId: 6, productName: 'Hamburguesa de pollo' },
      { groupId: 11, groupName: 'Bebida', productId: 8, productName: 'Agua' },
      { groupId: 11, groupName: 'Bebida', productId: 4, productName: 'Refresco de cola' },
    ],
  };

  it('describes the changes of the customer, also in the products of a kombo', () => {
    const removed = { kind: 'REMOVED', ingredientName: 'Lechuga', units: 0 };
    const bacon = { kind: 'EXTRA', ingredientName: 'Bacon', units: 2 };
    expect(lineDetailsText({ changes: [removed, bacon] })).toBe('sin lechuga, extra de bacon ×2');
    expect(
      lineDetailsText({
        size: 'SMALL',
        choices: [{ groupName: 'Hamburguesa', productName: 'Hamburguesa clásica', changes: [removed] }],
        changes: [],
      }),
    ).toBe('Pequeño · Hamburguesa: Hamburguesa clásica (sin lechuga)');
  });

  it('describes the size and the choices of a line, grouped by slot', () => {
    expect(lineDetailsText(kombo)).toBe('Grande · Hamburguesa: Hamburguesa de pollo · Bebida: Agua, Refresco de cola');
    expect(lineDetailsText({ size: 'SMALL', choices: [] })).toBe('Pequeño');
    // The lines of the old orders have no size or choices
    expect(lineDetailsText({ productName: 'Agua' })).toBe('');
  });

  it('adds them to the summary of an order', () => {
    const order = { lines: [{ quantity: 2, productName: 'Hamburguesa clásica' }, kombo] };

    expect(orderLinesSummary(order)).toBe(
      '2 × Hamburguesa clásica, 1 × Kombo a tu gusto (Grande · Hamburguesa: Hamburguesa de pollo · Bebida: Agua, Refresco de cola)',
    );
  });
});
