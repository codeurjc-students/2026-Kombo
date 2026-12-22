import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getSales } from './salesService';
import { startSession } from '../test-session';
import { addDays, toIsoDate, weekOf } from '../utils/sales';

// Integration test: real service and real REST API (backend running with the sample data, which has orders of the
// last two months). It only reads, so it can be repeated against the same database.
describe('salesService with the real REST API', () => {
  const lastWeek = weekOf(addDays(toIsoDate(new Date()), -7));

  beforeEach(() => {
    vi.stubEnv('VITE_API_URL', process.env.KOMBO_BACKEND_URL ?? 'https://localhost');
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('reads the sales of last week by day and the ones of a day by hour', async () => {
    await startSession('admin@kombo.com', 'admin');

    const week = await getSales({ from: lastWeek[0], to: lastWeek[6], groupBy: 'DAY' });
    const day = await getSales({ from: lastWeek[0], to: lastWeek[0], groupBy: 'HOUR' });

    expect(week.sales.map((point) => point.date)).toEqual(lastWeek);
    expect(week.topProducts).toHaveLength(5);
    expect(week.summary.profit).toBeCloseTo(week.summary.income - week.summary.expenses, 2);
    // The hours of Monday add up the bar of Monday in the week
    expect(day.sales.reduce((sum, point) => sum + point.income, 0)).toBeCloseTo(week.sales[0].income, 2);
  });

  it('does not show the sales to an employee', async () => {
    await startSession('employee@kombo.com', 'employee');

    const error = await getSales({ from: lastWeek[0], to: lastWeek[6], groupBy: 'DAY' }).catch((err) => err);

    expect(error.status).toBe(403);
  });
});
