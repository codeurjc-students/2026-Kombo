import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from './httpClient';
import {
  createIngredient,
  deleteIngredient,
  getIngredient,
  getInventoryPage,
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
    const page = await getInventoryPage({ size: 100 });
    return page.content.find((ingredient) => ingredient.name === name);
  }

  it('adds, changes, writes the stock and deletes an ingredient', async () => {
    const name = `Cebolla ${Date.now()}`;
    const created = await createIngredient({ name, unit: 'g', stock: 500, alertLimit: 100, unitCost: 0.0025 });
    expect(created).toMatchObject({ name, unit: 'g', stock: 500, lowStock: false });

    const updated = await updateIngredient(created.id, { name, unit: 'g', stock: 50, alertLimit: 100, unitCost: 0.003 });
    expect(updated.lowStock).toBe(true);
    expect(updated.unitCost).toBe(0.003);
    // The administrator also filters the ingredients that need stock
    const lowOnes = await getInventoryPage({ size: 100, lowStock: true });
    expect(lowOnes.content.map((ingredient) => ingredient.name)).toContain(name);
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

  // The vanilla ice cream is only used by the chocolate sundae, which no other integration test orders: the test files
  // run in parallel, so an ingredient shared with them (the water bottles, for example) could change in between
  it('takes the ingredients of an order from the stock', async () => {
    const iceCream = await ingredientNamed('Helado de vainilla');
    const sundae = (await getProductPage({ category: 'Desserts', size: 20 })).content.find(
      (product) => product.name === 'Sundae de chocolate',
    );

    // The administrator does not place orders: the order is placed by an anonymous customer
    vi.unstubAllGlobals();
    await createOrder({
      lines: [{ productId: sundae.id, quantity: 2 }],
      deliveryType: 'TAKE_AWAY',
      paymentMethod: 'CARD',
      customerName: 'Prueba inventario',
      customerEmail: 'inventory-client@example.com',
    });

    await startSession('admin@kombo.com', 'admin');
    // 150 g of ice cream in each sundae
    expect((await getIngredient(iceCream.id)).stock).toBe(iceCream.stock - 300);
    // The stock is put back for the next runs
    await updateIngredientStock(iceCream.id, iceCream.stock);
  });

  // Bacon is the only sample ingredient below its alert limit
  it('shows the inventory to employees, the low ones first, but does not let them change it', async () => {
    await startSession('employee@kombo.com', 'employee');

    const inventory = await getInventoryPage({ size: 100 });
    const lowOnes = await getInventoryPage({ size: 100, lowStock: true });

    expect(inventory.content.map((ingredient) => ingredient.name)).toContain('Pan de hamburguesa');
    const firstOk = inventory.content.findIndex((ingredient) => !ingredient.lowStock && ingredient.stock > 0);
    expect(inventory.content.slice(firstOk).every((ingredient) => !ingredient.lowStock)).toBe(true);
    expect(inventory.content.slice(0, firstOk).map((ingredient) => ingredient.name)).toContain('Bacon');
    expect(lowOnes.content.length).toBeGreaterThan(0);
    expect(lowOnes.content.every((ingredient) => ingredient.lowStock || ingredient.stock === 0)).toBe(true);
    const error = await getIngredient(1).catch((err) => err);
    expect(error.status).toBe(403);
  });
});
