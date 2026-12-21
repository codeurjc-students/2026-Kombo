import { changesRequest } from '../utils/customization';
import { apiFetch, apiUrl } from './httpClient';

const ORDERS_PATH = '/api/v1/orders';

// Places an order and returns it with its number.
// order: { lines: [{ productId, quantity, size, choices: [{ groupId, productId }] }], deliveryType, deliveryAddress,
//          paymentMethod, customerName, customerEmail, customerPhone }
export function createOrder(order) {
  return apiFetch(ORDERS_PATH, { method: 'POST', body: order });
}

// Detail of an order: the customer who placed it, employees or the administrator (403 for other users)
export function getOrder(id) {
  return apiFetch(`${ORDERS_PATH}/${id}`);
}

// URL of the PDF ticket of an order, which the browser opens to print it or save it. The code of the order lets the
// customer who placed it open it without a session (an anonymous customer); the employees and the administrator open
// any ticket, and a customer the ones of their orders, with their session.
export function ticketUrl(order) {
  const query = order.ticketCode ? `?${new URLSearchParams({ code: order.ticketCode })}` : '';
  return apiUrl(`${ORDERS_PATH}/${order.id}/ticket${query}`);
}

// Statuses of the dashboard of the employees
export const PENDING_STATUSES = ['IN_PREPARATION', 'READY'];
export const FINISHED_STATUSES = ['DELIVERED', 'CANCELLED'];

// Employees and the administrator: the orders in the statuses, one page at a time.
// sort: 'createdAt,asc' (oldest first, the default of the server) or 'createdAt,desc'.
// since: only the orders placed from that local date and time, as 'YYYY-MM-DDTHH:mm:ss'.
export function getOrders({ statuses = [], since, page = 0, size = 10, sort = 'createdAt,asc' } = {}) {
  const params = new URLSearchParams({ page, size, sort });
  statuses.forEach((status) => params.append('status', status));
  if (since) {
    params.set('since', since);
  }
  return apiFetch(`${ORDERS_PATH}?${params}`);
}

// 00:00 of today in local time, as getOrders expects it in since
export function startOfToday(now = new Date()) {
  const pad = (value) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T00:00:00`;
}

// Employees and the administrator: { status } to change the status, { paid: true } to mark a cash order as paid.
// 409 if the order cannot change that way (for example, delivering an order that is not paid).
export function updateOrder(id, changes) {
  return apiFetch(`${ORDERS_PATH}/${id}`, { method: 'PATCH', body: changes });
}

// A customer cancels one of their orders in preparation or ready (409 for any other status). Returns the order with
// its cancellationFee: the money the restaurant keeps (a percentage of a paid order that was already ready).
export function cancelOrder(id) {
  return apiFetch(`${ORDERS_PATH}/${id}`, { method: 'PATCH', body: { status: 'CANCELLED' } });
}

// Order history of the logged in user, the most recent first
export function getMyOrders({ page = 0, size = 4 } = {}) {
  return apiFetch(`/api/v1/users/me/orders?${new URLSearchParams({ page, size })}`);
}

// A line of the cart, of a past order or of the customization screen as the server receives it: the product, the
// units, the size, the chosen products and the changes of the customer (never a price: the server calculates it).
// A line of the screen already has its customization; a line of the cart or of an order has its changes. Without
// them, the customization is not sent (the server gives the product its default ingredients).
export function lineRequest(line) {
  return {
    productId: line.product?.id ?? line.productId,
    quantity: line.quantity,
    size: line.size ?? null,
    choices: (line.choices ?? []).map((choice) => ({
      groupId: choice.groupId,
      productId: choice.productId,
      ...withCustomization(choice),
    })),
    ...withCustomization(line),
  };
}

// { customization } of a line or a choice, or nothing when it has no customization or changes
function withCustomization(item) {
  const customization = item.customization ?? changesRequest(item.changes);
  return customization ? { customization } : {};
}

// Turns the items of the cart into the lines of an order
export function orderLinesFromCart(items) {
  return items.map(lineRequest);
}

// Prices lines with the current prices of the server: { lines: [{ key, product, quantity, size, sizeSupplement,
// unitPrice, subtotal, choices }], subtotal, warnings }. The products that are no longer on the menu are left out
// and the choices that are no longer valid are replaced by the default ones; warnings explains it (in Spanish).
export function quoteLines(lines) {
  return apiFetch('/api/v1/quotes', { method: 'POST', body: { lines: lines.map(lineRequest) } });
}
