import { describe, expect, it } from 'vitest';
import {
  canCustomize,
  changesRequest,
  changesTextParts,
  customizationRequest,
  defaultCustomization,
  groupUnits,
} from './customization';

const SUNDAE = {
  id: 9,
  name: 'Sundae',
  ingredientsRemovable: true,
  ingredients: [{ id: 14, name: 'Helado de vainilla' }],
  extras: [],
  ingredientGroups: [
    {
      id: 1,
      name: 'Sirope',
      includedUnits: 1,
      maxUnits: 3,
      extraPrice: 0.5,
      options: [{ id: 15, name: 'Sirope de chocolate' }, { id: 16, name: 'Sirope de caramelo' }],
      defaultIngredient: { id: 15, name: 'Sirope de chocolate' },
    },
  ],
};

describe('customization', () => {
  it('knows which products can be customized', () => {
    expect(canCustomize(SUNDAE)).toBe(true);
    expect(canCustomize({ ingredientsRemovable: false, ingredients: [{ id: 1 }], extras: [], ingredientGroups: [] }))
      .toBe(false);
    // A kombo or a drink of the server without these fields
    expect(canCustomize({ ingredientsRemovable: false, ingredients: [] })).toBe(false);
  });

  it('starts with every ingredient and the included units of the default of each group', () => {
    expect(defaultCustomization(SUNDAE)).toEqual({ removed: [], extras: {}, groups: { 1: { 15: 1 } } });
    expect(groupUnits({ 15: 1, 16: 2 })).toBe(3);
  });

  it('sends the removed ingredients, the extras and the units chosen in each group, without the zeros', () => {
    const customization = { removed: [14], extras: { 30: 2, 31: 0 }, groups: { 1: { 15: 0, 16: 2 } } };

    expect(customizationRequest(customization)).toEqual({
      removedIngredientIds: [14],
      added: [
        { groupId: null, ingredientId: 30, units: 2 },
        { groupId: 1, ingredientId: 16, units: 2 },
      ],
    });
  });

  // The changes of a line of the cart or of an order go back to the server as they came
  it('turns the changes of a line back into a customization', () => {
    const changes = [
      { kind: 'REMOVED', ingredientId: 14, ingredientName: 'Cebolla', units: 0, groupId: null, groupName: null },
      { kind: 'EXTRA', ingredientId: 30, ingredientName: 'Bacon', units: 2, groupId: null, groupName: null },
      { kind: 'CHOSEN', ingredientId: 16, ingredientName: 'Sirope de caramelo', units: 2, groupId: 1, groupName: 'Sirope' },
    ];

    expect(changesRequest(changes)).toEqual({
      removedIngredientIds: [14],
      added: [
        { groupId: null, ingredientId: 30, units: 2 },
        { groupId: 1, ingredientId: 16, units: 2 },
      ],
    });
    expect(changesRequest(undefined)).toBeNull();
    expect(changesTextParts(changes)).toEqual(['sin cebolla, extra de bacon ×2', 'Sirope: Sirope de caramelo ×2']);
    expect(changesTextParts([])).toEqual([]);
  });
});
