// Customization of a product by the customer: the ingredients removed, the extras of its category and the
// ingredients chosen in its groups (for example the syrup of an ice cream).
// In the customization screen it is kept as { removed: [ingredientId], extras: { ingredientId: units },
// groups: { groupId: { ingredientId: units } } }; the server receives it as { removedIngredientIds, added }; and the
// lines of the cart and of the orders have it as changes: [{ kind, ingredientId, ingredientName, units, groupId,
// groupName }] (REMOVED, EXTRA or CHOSEN).

// Whether the customer can change something of a product (its detail, GET /products/{id})
export function canCustomize(detail) {
  return (
    (detail.ingredientsRemovable && detail.ingredients.length > 0) ||
    (detail.extras ?? []).length > 0 ||
    (detail.ingredientGroups ?? []).length > 0
  );
}

// Without changes: every ingredient, no extras and the included units of the default ingredient of each group
export function defaultCustomization(detail) {
  return {
    removed: [],
    extras: {},
    groups: Object.fromEntries(
      (detail.ingredientGroups ?? []).map((group) => [
        group.id,
        group.includedUnits > 0 ? { [group.defaultIngredient.id]: group.includedUnits } : {},
      ]),
    ),
  };
}

// Units chosen in a group
export function groupUnits(units) {
  return Object.values(units ?? {}).reduce((total, each) => total + each, 0);
}

// The customization of the screen as the server receives it
export function customizationRequest(customization) {
  const added = [
    ...Object.entries(customization.extras)
      .filter(([, units]) => units > 0)
      .map(([ingredientId, units]) => ({ groupId: null, ingredientId: Number(ingredientId), units })),
    ...Object.entries(customization.groups).flatMap(([groupId, units]) =>
      Object.entries(units)
        .filter(([, each]) => each > 0)
        .map(([ingredientId, each]) => ({ groupId: Number(groupId), ingredientId: Number(ingredientId), units: each })),
    ),
  ];
  return { removedIngredientIds: customization.removed, added };
}

// The changes of a line of the cart or of an order as the server receives them again (null for a line without
// changes, for example the carts saved before the customization existed: the server gives it the defaults)
export function changesRequest(changes) {
  if (!changes) {
    return null;
  }
  return {
    removedIngredientIds: changes.filter((change) => change.kind === 'REMOVED').map((change) => change.ingredientId),
    added: changes
      .filter((change) => change.kind !== 'REMOVED')
      .map((change) => ({ groupId: change.groupId ?? null, ingredientId: change.ingredientId, units: change.units })),
  };
}

const times = (units) => (units > 1 ? ` ×${units}` : '');

// "sin lechuga, extra de bacon ×2" and "Sirope: Sirope de fresa ×2" (a part for the removed and extra ingredients,
// and one for each group); empty without changes
export function changesTextParts(changes) {
  const parts = [];
  const simple = (changes ?? [])
    .filter((change) => change.kind !== 'CHOSEN')
    .map((change) =>
      change.kind === 'REMOVED'
        ? `sin ${change.ingredientName.toLowerCase()}`
        : `extra de ${change.ingredientName.toLowerCase()}${times(change.units)}`,
    );
  if (simple.length > 0) {
    parts.push(simple.join(', '));
  }
  const groups = new Map();
  (changes ?? [])
    .filter((change) => change.kind === 'CHOSEN')
    .forEach((change) => {
      groups.set(change.groupName, [...(groups.get(change.groupName) ?? []), `${change.ingredientName}${times(change.units)}`]);
    });
  groups.forEach((names, groupName) => parts.push(`${groupName}: ${names.join(', ')}`));
  return parts;
}
