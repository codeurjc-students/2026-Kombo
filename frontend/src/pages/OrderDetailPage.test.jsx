import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { CART_STORAGE_KEY } from '../context/CartProvider';
import { ApiError } from '../services/httpClient';
import { cancelOrder, getOrder, quoteLines } from '../services/orderService';
import { getSettings } from '../services/settingsService';
import { CUSTOMER, EMPLOYEE, fakeQuote, renderApp } from '../test-utils';

vi.mock('../services/orderService', () => ({
  getOrder: vi.fn(),
  getMyOrders: vi.fn(),
  cancelOrder: vi.fn(),
  quoteLines: vi.fn(),
  ticketUrl: (order) => `/api/v1/orders/${order.id}/ticket`,
}));
vi.mock('../services/settingsService', () => ({ getSettings: vi.fn() }));

// Order as returned by GET /api/v1/orders/{id}. The burger costs 9,00 € now: the line keeps the 8,50 € paid.
const ORDER = {
  id: 7,
  orderNumber: 1007,
  status: 'DELIVERED',
  createdAt: '2026-11-09T10:00:00',
  deliveryType: 'DELIVERY',
  deliveryAddress: 'Calle Mayor 1',
  paymentMethod: 'CASH',
  paid: true,
  lines: [
    {
      id: 70,
      productName: 'Hamburguesa clásica',
      product: { id: 1, name: 'Hamburguesa clásica', price: 9 },
      quantity: 2,
      unitPrice: 8.5,
      subtotal: 17,
    },
    { id: 71, productName: 'Agua', product: { id: 8, name: 'Agua', price: 1.5 }, quantity: 1, unitPrice: 1.5, subtotal: 1.5 },
  ],
  subtotal: 18.5,
  deliveryCost: 2.5,
  total: 21,
};

function amount(testId) {
  return screen.getByTestId(testId).textContent.replaceAll(' ', ' ');
}

describe('OrderDetailPage', () => {
  beforeEach(() => {
    getOrder.mockReset().mockResolvedValue(ORDER);
    cancelOrder.mockReset();
    getSettings.mockResolvedValue({ deliveryCost: 2.5, freeDeliveryThreshold: 25, cancellationFeePercent: 80 });
  });

  it('shows the products with the price paid, the delivery, the payment and the totals', async () => {
    renderApp('/orders/7', { user: CUSTOMER });

    expect(await screen.findByRole('heading', { name: 'Pedido nº 1007' })).toBeInTheDocument();
    expect(getOrder).toHaveBeenCalledWith('7');
    expect(screen.getByText('Entregado')).toBeInTheDocument();
    expect(screen.getByText('A domicilio')).toBeInTheDocument();
    expect(screen.getByText('Calle Mayor 1')).toBeInTheDocument();
    expect(screen.getByText('Efectivo - Pagado')).toBeInTheDocument();
    const rows = within(screen.getByRole('table')).getAllByRole('row').map((row) => row.textContent.replaceAll(' ', ' '));
    expect(rows.slice(1)).toEqual(['Hamburguesa clásica28,50 €17,00 €', 'Agua11,50 €1,50 €']);
    expect(amount('summary-subtotal')).toBe('18,50 €');
    expect(amount('summary-delivery')).toBe('2,50 €');
    expect(amount('summary-total')).toBe('21,00 €');
    expect(screen.getByRole('button', { name: 'Descargar ticket (PDF)' })).toHaveAttribute(
      'href',
      '/api/v1/orders/7/ticket',
    );
  });

  it('repeats the order with the current prices', async () => {
    quoteLines.mockImplementation(
      fakeQuote({ 1: { id: 1, name: 'Hamburguesa clásica', price: 9 }, 8: { id: 8, name: 'Agua', price: 1.5 } }),
    );
    const { router } = renderApp('/orders/7', { user: CUSTOMER });

    fireEvent.click(await screen.findByRole('button', { name: 'Repetir pedido' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/cart'));
    // The cart is saved in sessionStorage just after the navigation: wait for it
    await waitFor(() =>
      expect(JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY))).toEqual([
        { key: '1||', product: { id: 1, name: 'Hamburguesa clásica', price: 9 }, size: null, choices: [], unitPrice: 9, quantity: 2 },
        { key: '8||', product: { id: 8, name: 'Agua', price: 1.5 }, size: null, choices: [], unitPrice: 1.5, quantity: 1 },
      ]),
    );
  });

  // The size and the choices of the line are shown and copied when the order is repeated; the server replaces a
  // choice that is no longer valid and the cart shows its warning
  it('shows the size and choices of a line and repeats them, with the warnings of the server', async () => {
    const choice = { groupId: 10, groupName: 'Bebida', productId: 8, productName: 'Agua' };
    getOrder.mockResolvedValue({
      ...ORDER,
      lines: [
        {
          id: 71,
          productName: 'Kombo a tu gusto',
          product: { id: 9, name: 'Kombo a tu gusto', price: 10.5 },
          quantity: 1,
          size: 'LARGE',
          sizeSupplement: 1,
          unitPrice: 11.5,
          subtotal: 11.5,
          choices: [choice],
        },
      ],
    });
    quoteLines.mockResolvedValue({
      lines: [
        {
          key: '9|LARGE|10:4',
          product: { id: 9, name: 'Kombo a tu gusto', price: 10.5 },
          quantity: 1,
          size: 'LARGE',
          unitPrice: 11.5,
          choices: [{ ...choice, productId: 4, productName: 'Refresco de cola' }],
        },
      ],
      warnings: ['Una elección de «Bebida» en «Kombo a tu gusto» ya no está disponible.'],
    });
    renderApp('/orders/7', { user: CUSTOMER });

    expect(await screen.findByText('Grande · Bebida: Agua')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Repetir pedido' }));

    expect(await screen.findByTestId('cart-warnings')).toHaveTextContent('ya no está disponible');
    expect(screen.getByText('Grande · Bebida: Refresco de cola')).toBeInTheDocument();
    expect(quoteLines.mock.calls[0][0][0]).toMatchObject({ size: 'LARGE', choices: [choice] });
  });

  it('only offers to repeat the order to customers', async () => {
    renderApp('/orders/7', { user: EMPLOYEE });

    await screen.findByRole('heading', { name: 'Pedido nº 1007' });
    expect(screen.queryByRole('button', { name: 'Repetir pedido' })).not.toBeInTheDocument();
    // The employees also open the ticket, in a new tab
    expect(screen.getByRole('button', { name: 'Descargar ticket (PDF)' })).toHaveAttribute('target', '_blank');
  });

  it('lets the customer cancel a ready order paying the fee of the settings', async () => {
    getOrder.mockResolvedValue({ ...ORDER, status: 'READY', paymentMethod: 'CARD' });
    cancelOrder.mockResolvedValue({ ...ORDER, status: 'CANCELLED', paymentMethod: 'CARD', cancellationFee: 16.8 });
    renderApp('/orders/7', { user: CUSTOMER });

    fireEvent.click(await screen.findByRole('button', { name: 'Cancelar pedido' }));
    const dialog = within(await screen.findByRole('dialog'));
    // 80% of 21,00 € is 16,80 €; 4,20 € are given back
    expect(await dialog.findByText(/se cobra el 80 % \(16,80.€\) y se te devolverán 4,20.€/)).toBeInTheDocument();
    fireEvent.click(dialog.getByRole('button', { name: 'Sí, cancelar el pedido' }));

    expect(await screen.findByText('Cancelado')).toBeInTheDocument();
    expect(cancelOrder).toHaveBeenCalledWith(7);
    expect(screen.getByText(/Tarjeta - Devuelto 4,20.€ \(cobrado 16,80.€\)/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancelar pedido' })).not.toBeInTheDocument();
  });

  it('gives back everything for an order in preparation and keeps the order when the server says no', async () => {
    getOrder.mockResolvedValue({ ...ORDER, status: 'IN_PREPARATION' });
    cancelOrder.mockRejectedValue(new ApiError(409, 'Order 7 cannot be cancelled'));
    renderApp('/orders/7', { user: CUSTOMER });

    fireEvent.click(await screen.findByRole('button', { name: 'Cancelar pedido' }));
    const dialog = within(await screen.findByRole('dialog'));
    expect(dialog.getByText(/Se te devolverá todo el importe \(21,00.€\)/)).toBeInTheDocument();
    fireEvent.click(dialog.getByRole('button', { name: 'Sí, cancelar el pedido' }));

    expect(await dialog.findByText(/Este pedido ya no se puede cancelar/)).toBeInTheDocument();
    fireEvent.click(dialog.getByRole('button', { name: 'Volver' }));
    expect(screen.getByText('En preparación')).toBeInTheDocument();
  });

  it('does not show wrong amounts when the settings have no cancellation percentage', async () => {
    getSettings.mockResolvedValue({ deliveryCost: 2.5, freeDeliveryThreshold: 25 });
    getOrder.mockResolvedValue({ ...ORDER, status: 'READY', paymentMethod: 'CARD' });
    renderApp('/orders/7', { user: CUSTOMER });

    fireEvent.click(await screen.findByRole('button', { name: 'Cancelar pedido' }));
    const dialog = within(await screen.findByRole('dialog'));

    expect(await dialog.findByText(/se cobra un gasto de cancelación y se te devolverá el resto/)).toBeInTheDocument();
    expect(dialog.queryByText(/NaN|undefined/)).not.toBeInTheDocument();
  });

  it('does not offer to cancel a delivered order', async () => {
    renderApp('/orders/7', { user: CUSTOMER });

    await screen.findByRole('heading', { name: 'Pedido nº 1007' });
    expect(screen.queryByRole('button', { name: 'Cancelar pedido' })).not.toBeInTheDocument();
  });

  it('shows 403 for the order of another user', async () => {
    getOrder.mockRejectedValueOnce(new ApiError(403, 'Access denied'));
    renderApp('/orders/8', { user: CUSTOMER });
    expect(await screen.findByRole('heading', { name: 'Este pedido no es tuyo' })).toBeInTheDocument();
  });

  it('shows the 404 page for an order that does not exist and errors with Reintentar', async () => {
    getOrder.mockRejectedValueOnce(new ApiError(404, 'Order 9 not found'));
    const { router } = renderApp('/orders/9', { user: CUSTOMER });
    expect(await screen.findByRole('heading', { name: 'Esta página no está en la carta' })).toBeInTheDocument();

    getOrder.mockRejectedValueOnce(new Error('offline'));
    await router.navigate('/orders/10');
    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('heading', { name: 'Pedido nº 1007' })).toBeInTheDocument();
  });

  it('needs a session', async () => {
    const { router } = renderApp('/orders/7');
    expect(await screen.findByRole('heading', { name: 'Inicia sesión' })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/login');
  });
});
