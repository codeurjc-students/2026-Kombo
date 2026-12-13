import { describe, expect, it } from 'vitest';
import { MAX_QUANTITY, cartCount, cartReducer, cartSubtotal, toCartItem } from './cartReducer';

// Lines priced by the server (POST /api/v1/quotes)
const BURGER = {
  key: '1||',
  product: { id: 1, name: 'Test Burger', price: 8.5, description: 'Not stored' },
  quantity: 1,
  size: null,
  sizeSupplement: null,
  unitPrice: 8.5,
  subtotal: 8.5,
  choices: [],
};
const DRINK = { ...BURGER, key: '2|MEDIUM|', product: { id: 2, name: 'Test Drink', price: 1.7 }, size: 'MEDIUM', unitPrice: 2.2 };
const CHOICE = { groupId: 10, groupName: 'Bebida', productId: 2, productName: 'Test Drink' };
const KOMBO_WITH_DRINK = {
  ...BURGER,
  key: '5|SMALL|10:2',
  product: { id: 5, name: 'Kombo', price: 9 },
  size: 'SMALL',
  unitPrice: 9,
  choices: [CHOICE],
};
const KOMBO_WITH_WATER = {
  ...KOMBO_WITH_DRINK,
  key: '5|SMALL|10:3',
  choices: [{ ...CHOICE, productId: 3, productName: 'Agua' }],
};

function cartWith(...actions) {
  return actions.reduce(cartReducer, []);
}

describe('cartReducer', () => {
  it('adds priced lines, keeping only the data the cart needs', () => {
    const items = cartWith({ type: 'add', line: BURGER }, { type: 'add', line: DRINK, quantity: 3 });

    expect(items).toEqual([
      { key: '1||', product: { id: 1, name: 'Test Burger', price: 8.5 }, size: null, choices: [], unitPrice: 8.5, quantity: 1 },
      { key: '2|MEDIUM|', product: { id: 2, name: 'Test Drink', price: 1.7 }, size: 'MEDIUM', choices: [], unitPrice: 2.2, quantity: 3 },
    ]);
  });

  it('adds to the units of the line with the same key, up to the maximum', () => {
    expect(cartWith({ type: 'add', line: BURGER }, { type: 'add', line: BURGER, quantity: 2 })[0].quantity).toBe(3);
    expect(cartWith({ type: 'add', line: BURGER, quantity: 98 }, { type: 'add', line: BURGER, quantity: 5 })[0].quantity)
      .toBe(MAX_QUANTITY);
  });

  it('keeps the changes of the customer, also none in a line priced since the customization exists', () => {
    const bacon = { kind: 'EXTRA', ingredientId: 30, ingredientName: 'Bacon', units: 2, groupId: null, groupName: null };
    const burger = { key: '1||[+30x2]', product: { id: 1, name: 'Hamburguesa', price: 8 }, quantity: 1, unitPrice: 10 };

    expect(toCartItem({ ...burger, changes: [bacon], customizationSupplement: 2 }).changes).toEqual([bacon]);
    // An ice cream without syrup keeps "no changes", so it is not given the default syrup again
    expect(toCartItem({ ...burger, changes: [], customizationSupplement: 0 }).changes).toEqual([]);
    // The lines of the carts and orders from before the customization have no changes
    expect(toCartItem({ ...burger, changes: [] })).not.toHaveProperty('changes');
  });

  it('keeps two equal kombos with different choices as two lines', () => {
    const items = cartWith({ type: 'add', line: KOMBO_WITH_DRINK }, { type: 'add', line: KOMBO_WITH_WATER });

    expect(items.map((item) => item.key)).toEqual(['5|SMALL|10:2', '5|SMALL|10:3']);
    expect(items[1].choices).toEqual([{ groupId: 10, groupName: 'Bebida', productId: 3, productName: 'Agua' }]);
  });

  it('changes the units of a line and removes it when they are 0', () => {
    const items = cartWith({ type: 'add', line: BURGER }, { type: 'add', line: DRINK });

    expect(cartReducer(items, { type: 'setQuantity', key: '1||', quantity: 4 })[0].quantity).toBe(4);
    expect(cartReducer(items, { type: 'setQuantity', key: '1||', quantity: 0 }).map((item) => item.key)).toEqual([
      '2|MEDIUM|',
    ]);
    expect(cartReducer(items, { type: 'setQuantity', key: '1||', quantity: 500 })[0].quantity).toBe(MAX_QUANTITY);
  });

  it('removes a line and empties the cart', () => {
    const items = cartWith({ type: 'add', line: BURGER }, { type: 'add', line: DRINK });

    expect(cartReducer(items, { type: 'remove', key: '2|MEDIUM|' }).map((item) => item.key)).toEqual(['1||']);
    expect(cartReducer(items, { type: 'clear' })).toEqual([]);
  });

  it('replaces the cart with the lines priced again by the server, joining the lines with the same key', () => {
    const items = cartWith({ type: 'add', line: BURGER }, { type: 'add', line: KOMBO_WITH_DRINK });

    const priced = cartReducer(items, {
      type: 'replace',
      lines: [
        { ...BURGER, unitPrice: 9 },
        { ...BURGER, quantity: 2, unitPrice: 9 },
      ],
    });

    expect(priced).toHaveLength(1);
    expect(priced[0]).toMatchObject({ key: '1||', unitPrice: 9, quantity: 3 });
  });

  it('reads an item of a cart saved before the sizes, with the key the server gives to a product without them', () => {
    expect(toCartItem({ product: { id: 4, name: 'Agua', price: 1.5 }, quantity: 2 })).toEqual({
      key: '4||',
      product: { id: 4, name: 'Agua', price: 1.5 },
      size: null,
      choices: [],
      unitPrice: 1.5,
      quantity: 2,
    });
  });

  it('ignores adding no units and rejects unknown actions', () => {
    expect(cartWith({ type: 'add', line: BURGER, quantity: 0 })).toEqual([]);
    expect(() => cartReducer([], { type: 'unknown' })).toThrow('Unknown cart action');
  });

  it('counts the units and sums the prices without rounding errors', () => {
    const items = cartWith({ type: 'add', line: BURGER, quantity: 2 }, { type: 'add', line: DRINK, quantity: 3 });

    expect(cartCount(items)).toBe(5);
    // 2 × 8.50 + 3 × 2.20 = 23.60 (with floating point numbers, 3 × 2.2 is 6.6000000000000005)
    expect(cartSubtotal(items)).toBe(23.6);
    expect(cartSubtotal([])).toBe(0);
  });
});
