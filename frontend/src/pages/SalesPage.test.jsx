import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
// The page downloads the charts when it is opened: loaded before, so the tests do not wait for the library
import '../components/SalesCharts';
import { getSales } from '../services/salesService';
import { ADMIN, EMPLOYEE, renderApp } from '../test-utils';
import { addDays, presetPeriod, toIsoDate, weekOf } from '../utils/sales';

vi.mock('../services/salesService', () => ({ getSales: vi.fn() }));

// The virtual DOM has no sizes, so the charts are not drawn: they are checked with the table of each one
globalThis.ResizeObserver ??= class {
  observe() {}
  unobserve() {}
  disconnect() {}
};

const TODAY = toIsoDate(new Date());
const COLA = { productId: 7, name: 'Cola', units: 3 };

const HOUR_REPORT = {
  summary: { orders: 2, income: 20.5, expenses: 6.25, profit: 14.25 },
  sales: [{ hour: 14, orders: 2, income: 20.5 }],
  topProducts: [COLA],
  productSales: [{ productId: 7, hour: 14, units: 3 }],
};
const EMPTY_REPORT = {
  summary: { orders: 0, income: 0, expenses: 0, profit: 0 },
  sales: [],
  topProducts: [],
  productSales: [],
};

// All the sales are of the first day
function dayReport(from) {
  return {
    ...HOUR_REPORT,
    sales: [{ date: from, orders: 2, income: 20.5 }],
    productSales: [{ productId: 7, date: from, units: 3 }],
  };
}

async function openData() {
  renderApp('/admin/sales', { user: ADMIN });
  await screen.findByRole('heading', { name: 'Datos de ventas' });
}

const rowOf = (chart, label) =>
  within(screen.getByRole('figure', { name: chart })).getByRole('row', { name: (name) => name.startsWith(label), hidden: true });

describe('SalesPage', () => {
  beforeEach(() => {
    getSales.mockReset().mockImplementation(({ from, groupBy }) =>
      Promise.resolve(groupBy === 'HOUR' ? HOUR_REPORT : dayReport(from)));
  });

  function expectPeriod(from, to) {
    return waitFor(() => {
      expect(getSales).toHaveBeenCalledWith({ from, to, groupBy: 'HOUR' });
      expect(getSales).toHaveBeenLastCalledWith({ from, to, groupBy: 'DAY' });
    });
  }

  it('shows the summary and the four charts of the last week', async () => {
    await openData();

    expect(await screen.findByRole('region', { name: /\d{4}$/ }))
      .toHaveTextContent(/Ventas20,50.€Gastos6,25.€Ganancias14,25.€Pedidos2/);
    expect(screen.getByRole('button', { name: 'Hace 1 semana' })).toHaveAttribute('aria-pressed', 'true');
    await expectPeriod(addDays(TODAY, -7), TODAY);
    expect(rowOf('Ventas por hora', '14 h')).toHaveTextContent(/14 h220,50.€/);
    expect(rowOf('Productos más vendidos por hora', '14 h')).toHaveTextContent('14 h3');
    expect(screen.getByRole('figure', { name: 'Ventas por día' })).toHaveTextContent(/220,50.€/);
    expect(screen.getByRole('figure', { name: 'Productos más vendidos por día' })).toHaveTextContent('Cola');
  });

  it('changes to the other periods until today', async () => {
    await openData();

    fireEvent.click(screen.getByRole('button', { name: 'Hace 1 día' }));
    await expectPeriod(addDays(TODAY, -1), TODAY);
    fireEvent.click(screen.getByRole('button', { name: 'Hace 2 días' }));
    await expectPeriod(addDays(TODAY, -2), TODAY);
    fireEvent.click(screen.getByRole('button', { name: 'Hace 1 mes' }));
    await expectPeriod(presetPeriod('one-month', TODAY).from, TODAY);
  });

  it('shows the week of the calendar of any day', async () => {
    await openData();

    fireEvent.click(screen.getByRole('button', { name: 'Elegir semana' }));
    const thisWeek = weekOf(TODAY);
    await expectPeriod(thisWeek[0], thisWeek[6]);
    fireEvent.change(screen.getByLabelText('Semana del día'), { target: { value: '2026-01-15' } });
    await expectPeriod('2026-01-12', '2026-01-18');

    expect(await screen.findByRole('region', { name: /^12.18 de enero de 2026$/ })).toBeInTheDocument();
    expect(rowOf('Ventas por día', 'Lunes')).toHaveTextContent(/Lunes220,50.€/);
    expect(rowOf('Ventas por día', 'Domingo')).toHaveTextContent(/Domingo00,00.€/);
  });

  it('shows the sales from a day to another and does not ask for a wrong period', async () => {
    await openData();

    fireEvent.click(screen.getByRole('button', { name: 'Elegir fechas' }));
    // It starts with the period that was on screen
    expect(screen.getByLabelText('Desde')).toHaveValue(addDays(TODAY, -7));
    expect(screen.getByLabelText('Hasta')).toHaveValue(TODAY);
    fireEvent.change(screen.getByLabelText('Desde'), { target: { value: addDays(TODAY, -20) } });
    fireEvent.change(screen.getByLabelText('Hasta'), { target: { value: addDays(TODAY, -10) } });
    await expectPeriod(addDays(TODAY, -20), addDays(TODAY, -10));

    const calls = getSales.mock.calls.length;
    fireEvent.change(screen.getByLabelText('Desde'), { target: { value: addDays(TODAY, -5) } });
    expect(screen.getByRole('alert')).toHaveTextContent('La fecha de inicio no puede ser posterior a la de fin.');
    expect(getSales).toHaveBeenCalledTimes(calls);
  });

  it('says when a period has no sales', async () => {
    getSales.mockResolvedValue(EMPTY_REPORT);
    await openData();

    expect(await screen.findAllByText('No hay ventas en este periodo.')).toHaveLength(4);
  });

  it('shows an error and tries again', async () => {
    getSales.mockRejectedValueOnce(new Error('offline'));
    await openData();

    fireEvent.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('figure', { name: 'Ventas por hora' })).toBeInTheDocument();
    expect(screen.queryByText('No hemos podido cargar los datos de ventas.')).not.toBeInTheDocument();
  });

  it('is only for the administrator', async () => {
    renderApp('/admin/sales', { user: EMPLOYEE });

    expect(await screen.findByText('403')).toBeInTheDocument();
    expect(getSales).not.toHaveBeenCalled();
  });
});
