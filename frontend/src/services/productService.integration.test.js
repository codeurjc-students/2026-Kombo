// @vitest-environment node
// Node.js environment (not jsdom): its fetch only accepts its own FormData and File for the uploads
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { startCustomerSession, startSession } from '../test-session';
import { ApiError } from './httpClient';
import {
  adminProductImageUrl,
  choiceGroupsRequest,
  createCombo,
  createProduct,
  getAdminProduct,
  getAdminProducts,
  getExtras,
  getIngredients,
  getProduct,
  replaceExtras,
  setProductActive,
  updateCombo,
  uploadProductImage,
} from './productService';

// Integration test: real service and real REST API (backend running with the sample data), logged in as the
// administrator. Products are never deleted, so everything created here is left deactivated at the end: the menu of
// the other tests (the sample products) does not change. Each run uses new names.
// A group of a kombo with a single option
function group(name, numberOfChoices, product) {
  return { name, numberOfChoices, allDrinks: false, optionIds: [product.id], defaultProductId: product.id };
}

describe('productService for the management of products with the real REST API', () => {
  const created = [];

  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  afterEach(async () => {
    // Kombos first: a product in an active kombo cannot be deactivated
    for (const product of created.reverse()) {
      await setProductActive(product.id, false).catch(() => null);
    }
    created.length = 0;
    vi.unstubAllGlobals();
  });

  async function newProduct(name, category = 'Burgers', ingredients = []) {
    const product = await createProduct({ name, price: 5, description: '', category, ingredients });
    created.push(product);
    return product;
  }

  it('creates a product with an ingredient and a picture of more than 1 MB', async () => {
    await startSession('admin@kombo.com', 'admin');
    const [ingredient] = await getIngredients();

    const product = await newProduct(`Hamburguesa test ${Date.now()}`, 'Burgers', [
      { ingredientId: ingredient.id, quantity: 2 },
    ]);
    expect(product).toMatchObject({ active: true, combo: false, ingredients: [{ id: ingredient.id, quantity: 2 }] });

    const picture = new Uint8Array(2 * 1024 * 1024);
    picture.set([0xff, 0xd8, 0xff]);
    const withPicture = await uploadProductImage(product.id, new File([picture], 'photo.jpg', { type: 'image/jpeg' }));
    const response = await fetch(adminProductImageUrl(product.id, withPicture.imageId));
    expect(response.headers.get('Content-Type')).toBe('image/jpeg');
    expect((await getProduct(product.id)).name).toBe(product.name);
  });

  it('creates and changes a kombo, which keeps its products from being deactivated', async () => {
    await startSession('admin@kombo.com', 'admin');
    const burger = await newProduct(`Hamburguesa test ${Date.now()}`);
    const drink = await newProduct(`Bebida test ${Date.now()}`, 'Drinks');
    const combo = await createCombo({
      name: `Kombo test ${Date.now()}`,
      price: 8,
      description: '',
      choiceGroups: [group('Hamburguesa', 1, burger), group('Bebida', 1, drink)],
    });
    created.push(combo);
    expect(combo).toMatchObject({ combo: true, category: 'Combos' });
    const changed = await updateCombo(combo.id, {
      name: combo.name,
      price: 7,
      choiceGroups: [group('Hamburguesas', 2, burger)],
    });
    expect(changed.choiceGroups).toEqual([
      expect.objectContaining({ name: 'Hamburguesas', numberOfChoices: 2, defaultProduct: expect.objectContaining({ id: burger.id }) }),
    ]);

    const error = await setProductActive(burger.id, false).catch((err) => err);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(409);
    expect(error.problem.products).toEqual([{ id: combo.id, name: combo.name }]);

    await setProductActive(combo.id, false);
    expect((await setProductActive(burger.id, false)).active).toBe(false);
    expect((await getProduct(burger.id).catch((err) => err)).status).toBe(404);
    const inactive = await getAdminProducts({ active: false, size: 100 });
    expect(inactive.content.map((product) => product.id)).toContain(burger.id);
  });

  it('removes a product from the options of its kombo with a new price, as the window of the products page does', async () => {
    await startSession('admin@kombo.com', 'admin');
    const sauce = await newProduct(`Salsa test ${Date.now()}`, 'Sides');
    const fries = await newProduct(`Patatas test ${Date.now()}`, 'Sides');
    const drink = await newProduct(`Bebida test ${Date.now()}`, 'Drinks');
    const combo = await createCombo({
      name: `Kombo test ${Date.now()}`,
      price: 4,
      description: '',
      choiceGroups: [
        { name: 'Acompañamiento', numberOfChoices: 1, allDrinks: false, optionIds: [fries.id, sauce.id], defaultProductId: fries.id },
        group('Bebida', 1, drink),
      ],
    });
    created.push(combo);
    const kombo = await getAdminProduct(combo.id);

    const changed = await updateCombo(kombo.id, {
      name: kombo.name,
      price: 3.5,
      description: kombo.description ?? '',
      choiceGroups: choiceGroupsRequest(kombo.choiceGroups).map((item) => ({
        ...item,
        optionIds: item.optionIds.filter((id) => id !== sauce.id),
      })),
    });

    expect(changed.price).toBe(3.5);
    expect(changed.choiceGroups[0].options.map((option) => option.id)).toEqual([fries.id]);
    expect((await setProductActive(sauce.id, false)).active).toBe(false);
  });

  it('activates again a kombo whose deactivated option is not its default, but not one whose default is', async () => {
    await startSession('admin@kombo.com', 'admin');
    const beef = await newProduct(`Ternera test ${Date.now()}`);
    const chicken = await newProduct(`Pollo test ${Date.now()}`);
    const drink = await newProduct(`Bebida test ${Date.now()}`, 'Drinks');
    const combo = await createCombo({
      name: `Kombo test ${Date.now()}`,
      price: 6,
      description: '',
      choiceGroups: [
        { name: 'Hamburguesa', numberOfChoices: 1, allDrinks: false, optionIds: [beef.id, chicken.id], defaultProductId: beef.id },
        group('Bebida', 1, drink),
      ],
    });
    created.push(combo);
    await setProductActive(combo.id, false);
    await setProductActive(chicken.id, false);

    expect((await setProductActive(combo.id, true)).active).toBe(true);
    expect((await getProduct(combo.id)).choiceGroups[0].options.map((option) => option.id)).toEqual([beef.id]);

    await setProductActive(combo.id, false);
    await setProductActive(beef.id, false);
    const error = await setProductActive(combo.id, true).catch((err) => err);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(409);
    expect(error.problem.products.map((product) => product.id)).toEqual([beef.id]);
  });

  // Customization: the extras of the burgers (put back at the end) and a product with a group of ingredients
  it('changes the extras of the burgers and creates a product with a group of ingredients', async () => {
    await startSession('admin@kombo.com', 'admin');
    const ingredients = await getIngredients();
    const caramel = ingredients.find((ingredient) => ingredient.name === 'Sirope de caramelo');
    const strawberry = ingredients.find((ingredient) => ingredient.name === 'Sirope de fresa');
    const cheddar = ingredients.find((ingredient) => ingredient.name === 'Queso cheddar');
    const sampleExtras = await getExtras('Burgers');

    try {
      const extras = await replaceExtras('Burgers', [{ ingredientId: cheddar.id, quantity: 1, price: 0.9, maxUnits: 1 }]);
      expect(extras.map((extra) => extra.name)).toEqual(['Queso cheddar']);
      expect((await getExtras('Burgers')).map((extra) => extra.maxUnits)).toEqual([1]);
      // The desserts have no extras: they are customized with their groups of ingredients
      expect((await replaceExtras('Desserts', []).catch((error) => error)).status).toBe(400);

      const product = await createProduct({
        name: `Helado test ${Date.now()}`,
        price: 3,
        description: '',
        category: 'Desserts',
        ingredients: [],
        ingredientGroups: [
          {
            name: 'Sirope',
            includedUnits: 1,
            maxUnits: 2,
            extraPrice: 0.5,
            quantity: 30,
            optionIds: [caramel.id, strawberry.id],
            defaultIngredientId: strawberry.id,
          },
        ],
      });
      created.push(product);
      const detail = await getProduct(product.id);
      expect(detail.customizable).toBe(true);
      expect(detail.ingredientGroups[0].defaultIngredient.name).toBe('Sirope de fresa');
      expect(detail.extras).toEqual([]);
    } finally {
      await replaceExtras('Burgers', sampleExtras);
    }
  });

  it('is only for the administrator', async () => {
    await startCustomerSession('client-products');

    const error = await getAdminProducts().catch((err) => err);

    expect(error.status).toBe(403);
  });
});
