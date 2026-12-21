import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiFetch } from './httpClient';
import { cancelOrder, createOrder, getMyOrders, getOrder, getOrders, orderLinesFromCart, PENDING_STATUSES, quoteLines, startOfToday, ticketUrl, updateOrder } from './orderService';
import { getSettings, updateSettings } from './settingsService';

vi.mock('./httpClient', () => ({ apiFetch: vi.fn(), apiUrl: (path) => path }));

describe('orderService and settingsService', () => {
  beforeEach(() => {
    apiFetch.mockReset().mockResolvedValue({});
  });

  it('builds the URL of the PDF ticket, with the code of the order when it has one', () => {
    expect(ticketUrl({ id: 5, ticketCode: 'a1b2-c3' })).toBe('/api/v1/orders/5/ticket?code=a1b2-c3');
    expect(ticketUrl({ id: 5 })).toBe('/api/v1/orders/5/ticket');
  });

  it('reads the orders of the dashboard by status and age', async () => {
    await getOrders({ statuses: PENDING_STATUSES });
    await getOrders({ statuses: ['DELIVERED'], since: '2026-11-22T00:00:00', page: 1, sort: 'createdAt,desc' });

    expect(apiFetch.mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/orders?page=0&size=10&sort=createdAt%2Casc&status=IN_PREPARATION&status=READY',
      '/api/v1/orders?page=1&size=10&sort=createdAt%2Cdesc&status=DELIVERED&since=2026-11-22T00%3A00%3A00',
    ]);
  });

  it('gives 00:00 of today in local time', () => {
    expect(startOfToday(new Date(2026, 0, 5, 18, 30))).toBe('2026-01-05T00:00:00');
  });

  it('changes an order with PATCH', async () => {
    await updateOrder(7, { paid: true });

    expect(apiFetch).toHaveBeenCalledWith('/api/v1/orders/7', { method: 'PATCH', body: { paid: true } });
  });

  it('sends the order with POST', async () => {
    const order = { lines: [{ productId: 1, quantity: 2 }], deliveryType: 'EAT_IN' };

    await createOrder(order);

    expect(apiFetch).toHaveBeenCalledWith('/api/v1/orders', { method: 'POST', body: order });
  });

  it('reads an order and the history of the logged in user', async () => {
    await getOrder(7);
    await getMyOrders();
    await getMyOrders({ page: 2, size: 10 });

    expect(apiFetch.mock.calls.map((call) => call[0])).toEqual([
      '/api/v1/orders/7',
      '/api/v1/users/me/orders?page=0&size=4',
      '/api/v1/users/me/orders?page=2&size=10',
    ]);
  });

  it('sends the ids, units, size and choices of the cart, never the prices', () => {
    const items = [
      { product: { id: 1, name: 'Test Burger', price: 8.5 }, quantity: 2 },
      {
        key: '5|LARGE|10:3',
        product: { id: 5, name: 'Kombo', price: 9 },
        unitPrice: 10,
        size: 'LARGE',
        quantity: 1,
        choices: [{ groupId: 10, groupName: 'Bebida', productId: 3, productName: 'Agua' }],
      },
    ];

    expect(orderLinesFromCart(items)).toEqual([
      { productId: 1, quantity: 2, size: null, choices: [] },
      { productId: 5, quantity: 1, size: 'LARGE', choices: [{ groupId: 10, productId: 3 }] },
    ]);
  });

  it('sends the changes of a line of the cart as its customization', () => {
    const line = {
      product: { id: 1 },
      quantity: 1,
      size: null,
      choices: [{ groupId: 10, productId: 3, changes: [{ kind: 'REMOVED', ingredientId: 7, units: 0 }] }],
      changes: [{ kind: 'EXTRA', ingredientId: 30, units: 2, groupId: null }],
    };

    expect(orderLinesFromCart([line])).toEqual([
      {
        productId: 1,
        quantity: 1,
        size: null,
        choices: [{ groupId: 10, productId: 3, customization: { removedIngredientIds: [7], added: [] } }],
        customization: { removedIngredientIds: [], added: [{ groupId: null, ingredientId: 30, units: 2 }] },
      },
    ]);
  });

  it('asks the server for the prices of some lines', async () => {
    await quoteLines([{ product: { id: 1 }, quantity: 2, unitPrice: 0.01 }]);

    expect(apiFetch).toHaveBeenLastCalledWith('/api/v1/quotes', {
      method: 'POST',
      body: { lines: [{ productId: 1, quantity: 2, size: null, choices: [] }] },
    });
  });

  it('reads and changes the settings', async () => {
    await getSettings();
    await updateSettings({ deliveryCost: 3.2, cancellationFeePercent: 80 });

    expect(apiFetch).toHaveBeenNthCalledWith(1, '/api/v1/settings');
    expect(apiFetch).toHaveBeenNthCalledWith(2, '/api/v1/settings', {
      method: 'PUT',
      body: { deliveryCost: 3.2, cancellationFeePercent: 80 },
    });
  });

  it('cancels an order of the customer with PATCH and the status CANCELLED', async () => {
    await cancelOrder(7);

    expect(apiFetch).toHaveBeenCalledWith('/api/v1/orders/7', { method: 'PATCH', body: { status: 'CANCELLED' } });
  });
});
