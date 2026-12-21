import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from './httpClient';
import {
  FINISHED_STATUSES,
  PENDING_STATUSES,
  cancelOrder,
  createOrder,
  getOrders,
  quoteLines,
  startOfToday,
  ticketUrl,
  updateOrder,
} from './orderService';
import { getSettings } from './settingsService';
import { getProduct, getProductPage } from './productService';
import { startCustomerSession, startSession } from '../test-session';

// Integration test: real services and real REST API (backend running with the sample data).
// The sample employee places a new counter order in every run, so the test can be repeated against the same
// database without changing the sample orders.
describe('orderService for the order dashboard with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  async function waterId() {
    const page = await getProductPage({ category: 'Drinks', size: 20 });
    return page.content.find((product) => product.name === 'Agua').id;
  }

  it('places a counter order, charges it, prepares it and delivers it', async () => {
    await startSession('employee@kombo.com', 'employee');
    const order = await createOrder({
      lines: [{ productId: await waterId(), quantity: 1 }],
      deliveryType: 'EAT_IN',
      paymentMethod: 'CASH',
      customerName: 'Mesa 4',
      customerEmail: '',
      customerPhone: '',
    });
    expect(order).toMatchObject({ customerName: 'Mesa 4', customerEmail: null, paid: false, status: 'IN_PREPARATION' });

    const pending = await getOrders({ statuses: PENDING_STATUSES, size: 100 });
    expect(pending.content.map((item) => item.id)).toContain(order.id);

    const notPaid = await updateOrder(order.id, { status: 'READY' })
      .then(() => updateOrder(order.id, { status: 'DELIVERED' }))
      .catch((err) => err);
    expect(notPaid).toBeInstanceOf(ApiError);
    expect(notPaid.status).toBe(409);

    await updateOrder(order.id, { paid: true });
    const delivered = await updateOrder(order.id, { status: 'DELIVERED' });
    expect(delivered).toMatchObject({ status: 'DELIVERED', paid: true });

    const finished = await getOrders({ statuses: FINISHED_STATUSES, since: startOfToday(), sort: 'createdAt,desc' });
    expect(finished.content[0].id).toBe(order.id);
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    const none = await getOrders({ statuses: FINISHED_STATUSES, since: startOfToday(tomorrow) });
    expect(none.content).toEqual([]);
  });

  it('lets a customer order without a phone to take away and cancel the order while it is in preparation', async () => {
    const settings = await getSettings();
    expect(settings.cancellationFeePercent).toBeGreaterThanOrEqual(0);
    await startCustomerSession('client-cancel');
    const order = await createOrder({
      lines: [{ productId: await waterId(), quantity: 1 }],
      deliveryType: 'TAKE_AWAY',
      paymentMethod: 'CARD',
      customerName: 'Ana',
      customerEmail: 'client-cancel@example.com',
      customerPhone: '',
    });
    expect(order).toMatchObject({ customerPhone: null, paid: true, status: 'IN_PREPARATION' });

    const cancelled = await cancelOrder(order.id);
    expect(cancelled).toMatchObject({ status: 'CANCELLED', paid: true, cancellationFee: 0 });

    const again = await cancelOrder(order.id).catch((err) => err);
    expect(again).toBeInstanceOf(ApiError);
    expect(again.status).toBe(409);
  });

  it('does not show the dashboard to customers', async () => {
    await startCustomerSession('client-dashboard');

    const error = await getOrders({ statuses: PENDING_STATUSES }).catch((err) => err);

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(403);
  });
});

// Open kombos and sizes: the server prices the lines (POST /api/v1/quotes), also for anonymous users
describe('quoteLines with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  it('prices an open kombo with a size and a choice, and replaces a choice that is not an option', async () => {
    const page = await getProductPage({ category: 'Combos', size: 20 });
    const kombo = await getProduct(page.content.find((product) => product.name === 'Kombo a tu gusto').id);
    const [burgerSlot, drinkSlot] = kombo.choiceGroups;
    const chicken = burgerSlot.options.find((option) => option.name === 'Hamburguesa de pollo');
    const water = drinkSlot.options.find((option) => option.name === 'Agua');
    const settings = await getSettings();

    const quote = await quoteLines([
      {
        productId: kombo.id,
        quantity: 2,
        size: 'LARGE',
        choices: [
          { groupId: burgerSlot.id, productId: chicken.id },
          { groupId: drinkSlot.id, productId: water.id },
        ],
      },
      // A burger is not a drink: the server uses the default drink and warns
      { productId: kombo.id, quantity: 1, choices: [{ groupId: drinkSlot.id, productId: chicken.id }] },
    ]);

    expect(quote.lines[0].unitPrice).toBeCloseTo(kombo.price + settings.largeSupplement, 2);
    expect(quote.lines[0].choices.map((choice) => choice.productName)).toEqual(['Hamburguesa de pollo', 'Agua']);
    expect(quote.lines[0].key).toBe(`${kombo.id}|LARGE|${burgerSlot.id}:${chicken.id},${drinkSlot.id}:${water.id}`);
    expect(quote.lines[1].size).toBe('SMALL');
    expect(quote.lines[1].choices.map((choice) => choice.productName)).toEqual([
      burgerSlot.defaultProduct.name,
      drinkSlot.defaultProduct.name,
    ]);
    expect(quote.warnings).toHaveLength(1);
  });
});

// The customization of a burger with the real REST API: the server checks the changes and adds the price of the
// extras. Nothing is saved.
describe('Customization of the products with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  it('prices a burger without an ingredient and with extras, and keeps the changes in the line', async () => {
    const page = await getProductPage({ category: 'Burgers', size: 20 });
    const burger = await getProduct(page.content.find((product) => product.name === 'Hamburguesa clásica').id);
    const lettuce = burger.ingredients.find((ingredient) => ingredient.name === 'Lechuga');
    const bacon = burger.extras.find((extra) => extra.name === 'Bacon');

    const quote = await quoteLines([
      {
        productId: burger.id,
        quantity: 1,
        size: null,
        choices: [],
        customization: {
          removedIngredientIds: [lettuce.id],
          added: [{ groupId: null, ingredientId: bacon.ingredientId, units: 2 }],
        },
      },
    ]);

    const [line] = quote.lines;
    expect(line.unitPrice).toBeCloseTo(Number(burger.price) + 2 * Number(bacon.price));
    expect(line.changes.map((change) => [change.kind, change.ingredientName])).toEqual([
      ['REMOVED', 'Lechuga'],
      ['EXTRA', 'Bacon'],
    ]);
    // The line of the cart sends its changes again and gets the same price
    const again = await quoteLines([{ ...line, product: { id: burger.id } }]);
    expect(again.lines[0].key).toBe(line.key);
    expect(again.lines[0].unitPrice).toBe(line.unitPrice);
  });

  it('rejects an order with a change that the product does not allow', async () => {
    const page = await getProductPage({ category: 'Drinks', size: 20 });
    const water = page.content.find((product) => product.name === 'Agua');

    const error = await createOrder({
      lines: [{ productId: water.id, quantity: 1, customization: { removedIngredientIds: [1], added: [] } }],
      deliveryType: 'TAKE_AWAY',
      paymentMethod: 'CARD',
      customerName: 'Ana',
      customerEmail: 'ana@example.com',
    }).catch((err) => err);

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(400);
  });
});

describe('PDF ticket with the real REST API', () => {
  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('opens the ticket of an anonymous order with its code, and the employees open it with their session', async () => {
    const page = await getProductPage({ category: 'Drinks', size: 20 });
    const water = page.content.find((product) => product.name === 'Agua');
    const order = await createOrder({
      lines: [{ productId: water.id, quantity: 2 }],
      deliveryType: 'TAKE_AWAY',
      paymentMethod: 'CARD',
      customerName: 'Ana',
      customerEmail: 'ana-ticket@example.com',
      customerPhone: '',
    });
    expect(order.ticketCode).toHaveLength(36);

    const ticket = await fetch(ticketUrl(order));
    expect(ticket.status).toBe(200);
    expect(ticket.headers.get('Content-Type')).toBe('application/pdf');
    expect(ticket.headers.get('Content-Disposition')).toContain(`ticket-${order.orderNumber}.pdf`);
    const start = new TextDecoder().decode((await ticket.arrayBuffer()).slice(0, 5));
    expect(start).toBe('%PDF-');

    // Without the code and without a session it is not given
    const withoutCode = await fetch(ticketUrl({ id: order.id }));
    expect(withoutCode.status).toBe(401);

    await startSession('employee@kombo.com', 'employee');
    const forTheEmployee = await fetch(ticketUrl({ id: order.id }), { credentials: 'include' });
    expect(forTheEmployee.status).toBe(200);
  });
});
