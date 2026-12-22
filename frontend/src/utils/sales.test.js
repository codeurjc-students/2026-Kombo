import { describe, expect, it } from 'vitest';
import {
  PRODUCT_COLORS,
  addDays,
  daySlots,
  formatPeriod,
  hourSlots,
  periodError,
  presetPeriod,
  productColors,
  productRows,
  salesRows,
  toIsoDate,
  weekOf,
} from './sales';

const REPORT = {
  sales: [{ hour: 9, orders: 1, income: 5 }, { hour: 14, orders: 2, income: 20.5 }],
  topProducts: [{ productId: 7, name: 'Cola', units: 3 }, { productId: 8, name: 'Agua', units: 1 }],
  productSales: [{ productId: 7, hour: 14, units: 3 }, { productId: 8, hour: 9, units: 1 }],
};

describe('sales', () => {
  it('uses the local date and adds days across months and the change of hour', () => {
    expect(toIsoDate(new Date(2026, 0, 5, 0, 30))).toBe('2026-01-05');
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDays('2026-10-25', 1)).toBe('2026-10-26');
  });

  it('gives the week from Monday to Sunday', () => {
    const week = weekOf('2026-12-20');
    expect(week[0]).toBe('2026-12-14');
    expect(week[6]).toBe('2026-12-20');
    expect(weekOf('2026-12-14')).toEqual(week);
  });

  it('gives the periods until today', () => {
    expect(presetPeriod('one-day', '2026-12-22')).toEqual({ from: '2026-12-21', to: '2026-12-22' });
    expect(presetPeriod('two-days', '2026-12-22').from).toBe('2026-12-20');
    expect(presetPeriod('one-week', '2026-12-22').from).toBe('2026-12-15');
    expect(presetPeriod('one-month', '2026-12-22').from).toBe('2026-11-22');
    expect(presetPeriod('one-month', '2027-01-15').from).toBe('2026-12-15');
    expect(presetPeriod('one-month', '2027-03-31').from).toBe('2027-02-28');
  });

  it('explains why a period is not valid', () => {
    const error = (from, to) => periodError({ from, to }, '2026-12-22');
    expect(error('2026-12-22', '2026-12-22')).toBeNull();
    expect(error('2025-12-23', '2026-12-22')).toBeNull();
    expect(error('2025-12-22', '2026-12-22')).toBe('Elige como máximo un año.');
    expect(error('', '2026-12-22')).toBe('Elige las dos fechas.');
    expect(error('2026-12-20', '2026-12-19')).toMatch('La fecha de inicio');
    expect(error('2026-12-20', '2026-12-23')).toMatch('La fecha de fin');
  });

  it('names the days of a week and writes the dates of a longer period', () => {
    const week = daySlots({ from: '2026-12-14', to: '2026-12-20' });
    expect(week).toHaveLength(7);
    expect(week[2]).toEqual({ key: '2026-12-16', label: 'Miércoles' });
    const longer = daySlots({ from: '2026-11-30', to: '2026-12-07' });
    expect(longer.map((slot) => slot.label)[1]).toBe('1 dic');
    expect(formatPeriod({ from: '2026-12-14', to: '2026-12-20' })).toMatch(/^14.20 de diciembre de 2026$/);
    expect(formatPeriod({ from: '2026-12-14', to: '2026-12-14' })).toBe('14 de diciembre de 2026');
  });

  it('fills the hours without sales with 0', () => {
    const slots = hourSlots(REPORT);
    expect(slots[0]).toEqual({ key: 9, label: '9 h' });
    expect(slots).toHaveLength(15);
    expect(hourSlots({ sales: [] })).toHaveLength(12);

    const rows = salesRows(REPORT, slots);
    expect(rows[1]).toEqual({ label: '10 h', orders: 0, income: 0 });
    expect(rows[5]).toEqual({ label: '14 h', orders: 2, income: 20.5 });
  });

  it('gives the units of each product in each day', () => {
    const report = { ...REPORT, productSales: [{ productId: 7, date: '2026-12-15', units: 3 }] };

    const rows = productRows(report, daySlots({ from: '2026-12-14', to: '2026-12-20' }));

    expect(rows[0]).toEqual({ label: 'Lunes', p7: 0, p8: 0 });
    expect(rows[1]).toEqual({ label: 'Martes', p7: 3, p8: 0 });
  });

  it('gives a different colour to each product', () => {
    const colors = productColors([9, 3, 1].map((productId) => ({ productId })));

    expect(colors).toEqual({ 9: PRODUCT_COLORS[0], 3: PRODUCT_COLORS[1], 1: PRODUCT_COLORS[2] });
  });
});
