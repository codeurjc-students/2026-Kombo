import { apiFetch } from './httpClient';

const SALES_PATH = '/api/v1/admin/sales';

// Sales of the paid orders from a day to another, both included (yyyy-mm-dd), only for the administrator. groupBy:
// 'HOUR' or 'DAY'. Returns { summary: { orders, income, expenses, profit }, sales: [{ hour | date, orders, income }],
// topProducts: [{ productId, name, units }], productSales: [{ productId, hour | date, units }] }; the hours and days
// without sales are not in the lists.
export function getSales({ from, to, groupBy }) {
  return apiFetch(`${SALES_PATH}?${new URLSearchParams({ from, to, groupBy })}`);
}
