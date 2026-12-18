import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from './httpClient';
import {
  createIngredient,
  deleteIngredient,
  getIngredient,
  getIngredientPage,
  updateIngredient,
  updateIngredientStock,
} from './ingredientService';
import { createOrder } from './orderService';
import { getProductPage } from './productService';
import { startSession } from '../test-session';

// Integration test: real service and real REST API (backend running with the sample data), as the sample
// administrator. Every run creates and deletes its own ingredient and puts back the stock it changes, so the test can
// be repeated against the same database.
describe('ingredientService with the real REST API', () => {
  beforeEach(async () => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
    await startSession('admin@kombo.com', 'admin');
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  async function ingredientNamed(name) {
    const page = await getIngredientPage({ size: 100 });
    return page.content.find((ingredient) => ingredient.name === name);
  }

  it('adds, changes, writes the stock and deletes an ingredient', async () => {
    const name = `Cebolla ${Date.now()}`;
    const created = await createIngredient({ name, unit: 'g', stock: 500, alertLimit: 100 });
    expect(created).toMatchObject({ name, unit: 'g', stock: 500, lowStock: false });

    const updated = await updateIngredient(created.id, { name, unit: 'g', stock: 50, alertLimit: 100 });
    expect(updated.lowStock).toBe(true);
    expect(await updateIngredientStock(created.id, 300)).toMatchObject({ stock: 300, lowStock: false });
    expect(await getIngredient(created.id)).toMatchObject({ stock: 300 });

    await deleteIngredient(created.id);
    const error = await getIngredient(created.id).catch((err) => err);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(404);
  });

  it('does not delete an ingredient that products use', async () => {
    const bread = await ingredientNamed('Pan de hamburguesa');

    const error = await deleteIngredient(bread.id).catch((err) => err);

    expect(error.status).toBe(409);
    expect(error.problem.products.map((product) => product.name)).toContain('Hamburguesa clásica');
  });

  it('takes the ingredients of an order from the stock', async () => {
    const bottles = await ingredientNamed('Botella de agua');
    const water = (await getProductPage({ category: 'Drinks', size: 20 })).content.find(
      (product) => product.name === 'Agua',
    );

    // The administrator does not place orders: the order is placed by an anonymous customer
    vi.unstubAllGlobals();
    await createOrder({
      lines: [{ productId: water.id, quantity: 2 }],
      deliveryType: 'TAKE_AWAY',
      paymentMethod: 'CARD',
      customerName: 'Prueba inventario',
      customerEmail: 'inventory-client@example.com',
    });

    await startSession('admin@kombo.com', 'admin');
    expect((await getIngredient(bottles.id)).stock).toBe(bottles.stock - 2);
    // The stock is put back for the next runs
    await updateIngredientStock(bottles.id, bottles.stock);
  });
});
