// Pure logic of the cart, used by CartProvider and tested on its own.
// The cart is a list of { key, product: { id, name, price }, size, choices, changes, unitPrice, quantity }. The lines
// come priced from the server (POST /api/v1/quotes): key identifies the line (product + size + choices + changes), so
// two equal kombos with different choices are two lines. The client never calculates a price; it only adds unitPrice × units.

export const MAX_QUANTITY = 99;

function clampQuantity(quantity) {
  return Math.min(MAX_QUANTITY, Math.max(0, Math.trunc(Number(quantity) || 0)));
}

// { changes } when there are changes of the customer, or nothing. A line priced since the customization exists
// (it has customizationSupplement) keeps its changes even when they are none, so a group left empty by the customer
// (for example an ice cream without syrup) stays empty when the cart is priced again.
function withChanges(changes, line) {
  return Array.isArray(changes) && (changes.length > 0 || line.customizationSupplement != null) ? { changes } : {};
}

// An item of the cart from a priced line of the server, or from a cart saved before the sizes and the open kombos
// ({ product: { id, name, price }, quantity }): it has no size or choices and keeps its price until the cart is
// priced again by the server. Its key is the one the server gives to a product without size or choices.
export function toCartItem(line, quantity = line.quantity) {
  const { id, name, price } = line.product;
  return {
    key: line.key ?? `${id}||`,
    product: { id, name, price },
    size: line.size ?? null,
    choices: (line.choices ?? []).map(({ groupId, groupName, productId, productName, changes }) => ({
      groupId,
      groupName,
      productId,
      productName,
      ...withChanges(changes, line),
    })),
    // Changes of the customer (not in the carts saved before the customization existed)
    ...withChanges(line.changes, line),
    unitPrice: Number(line.unitPrice ?? price),
    quantity: clampQuantity(quantity ?? 1),
  };
}

// Adds an item, or adds its units to the line with the same key
function merge(items, item) {
  if (item.quantity === 0) {
    return items;
  }
  if (items.some((current) => current.key === item.key)) {
    return items.map((current) =>
      current.key === item.key ? { ...current, quantity: clampQuantity(current.quantity + item.quantity) } : current,
    );
  }
  return [...items, item];
}

export function cartReducer(items, action) {
  switch (action.type) {
    case 'add':
      return merge(items, toCartItem(action.line, action.quantity));
    case 'replace':
      // The whole cart priced again by the server (the lines that are no longer on the menu are not there)
      return action.lines.map((line) => toCartItem(line)).reduce(merge, []);
    case 'setQuantity': {
      // A quantity of 0 removes the line
      const quantity = clampQuantity(action.quantity);
      if (quantity === 0) {
        return items.filter((item) => item.key !== action.key);
      }
      return items.map((item) => (item.key === action.key ? { ...item, quantity } : item));
    }
    case 'remove':
      return items.filter((item) => item.key !== action.key);
    case 'clear':
      return [];
    default:
      throw new Error(`Unknown cart action: ${action.type}`);
  }
}

export function cartCount(items) {
  return items.reduce((total, item) => total + item.quantity, 0);
}

// Sum of unit price × quantity, rounded to cents (the unit prices come from the server with two decimals)
export function cartSubtotal(items) {
  const cents = items.reduce((total, item) => total + Math.round(Number(item.unitPrice) * 100) * item.quantity, 0);
  return cents / 100;
}
