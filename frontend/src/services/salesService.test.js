import { expect, it, vi } from 'vitest';
import { apiFetch } from './httpClient';
import { getSales } from './salesService';

vi.mock('./httpClient', () => ({ apiFetch: vi.fn() }));

it('asks for the sales of a period by hour or by day', async () => {
  await getSales({ from: '2026-12-14', to: '2026-12-20', groupBy: 'DAY' });

  expect(apiFetch).toHaveBeenCalledWith('/api/v1/admin/sales?from=2026-12-14&to=2026-12-20&groupBy=DAY');
});
