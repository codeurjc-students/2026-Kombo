import { Suspense, lazy, useEffect, useState } from 'react';
import { Col, Row } from 'react-bootstrap';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import PeriodPicker from '../components/PeriodPicker';
import { getSales } from '../services/salesService';
import { formatPrice } from '../utils/format';
import {
  daySlots,
  formatPeriod,
  hourSlots,
  presetPeriod,
  productColors,
  productRows,
  salesRows,
  toIsoDate,
} from '../utils/sales';

// Downloaded only when the administrator opens the page: the charts library is big and nobody else uses it
const charts = () => import('../components/SalesCharts');
const SalesChart = lazy(() => charts().then((module) => ({ default: module.SalesChart })));
const ProductsChart = lazy(() => charts().then((module) => ({ default: module.ProductsChart })));

const INITIAL_OPTION = 'one-week';

// Page "Datos" of the administrator (/admin/sales): income, expenses and profit of the chosen period, and the charts
// of its sales and best-selling products by hour of the day and by day
export default function SalesPage() {
  const today = toIsoDate(new Date());
  const [period, setPeriod] = useState(() => presetPeriod(INITIAL_OPTION, today));
  const [state, setState] = useState({ period: null, reports: null, error: false });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let cancelled = false;
    Promise.all([getSales({ ...period, groupBy: 'HOUR' }), getSales({ ...period, groupBy: 'DAY' })])
      .then(([byHour, byDay]) => !cancelled && setState({ period, reports: { byHour, byDay }, error: false }))
      .catch(() => !cancelled && setState({ period, reports: null, error: true }));
    return () => {
      cancelled = true;
    };
  }, [period, attempt]);

  return (
    <section className="panel" aria-labelledby="sales-title">
      <h1 id="sales-title" className="page-title">Datos de ventas</h1>
      <PeriodPicker initialOption={INITIAL_OPTION} period={period} today={today} onChange={setPeriod} />
      {state.error && (
        <ErrorState message="No hemos podido cargar los datos de ventas." onRetry={() => setAttempt((n) => n + 1)} />
      )}
      {!state.error && !state.reports && <LoadingState label="Cargando datos de ventas…" />}
      {/* The previous data stays on screen while the new period is loading */}
      {state.reports && (
        <Suspense fallback={<LoadingState label="Cargando datos de ventas…" />}>
          <SalesReports period={state.period} {...state.reports} />
        </Suspense>
      )}
    </section>
  );
}

function SalesReports({ period, byHour, byDay }) {
  const hours = hourSlots(byHour);
  const days = daySlots(period);
  // Both reports are of the same period, so they have the same products
  const products = byDay.topProducts;
  const colors = productColors(products);

  return (
    <>
      <Summary title={formatPeriod(period)} summary={byDay.summary} />
      <p className="small text-secondary my-3">
        Solo cuentan los pedidos pagados y no cancelados. Los gastos son el coste de los ingredientes de esos pedidos.
        {period.from !== period.to && ' En las gráficas por hora, cada barra suma esa hora de todos los días.'}
      </p>
      <Row className="g-4">
        <Col lg={6}>
          <SalesChart title="Ventas por hora" slotName="Hora" rows={salesRows(byHour, hours)} />
        </Col>
        <Col lg={6}>
          <ProductsChart
            title="Productos más vendidos por hora"
            slotName="Hora"
            rows={productRows(byHour, hours)}
            products={products}
            colors={colors}
          />
        </Col>
        <Col lg={6}>
          <SalesChart title="Ventas por día" slotName="Día" rows={salesRows(byDay, days)} />
        </Col>
        <Col lg={6}>
          <ProductsChart
            title="Productos más vendidos por día"
            slotName="Día"
            rows={productRows(byDay, days)}
            products={products}
            colors={colors}
          />
        </Col>
      </Row>
    </>
  );
}

function Summary({ title, summary }) {
  return (
    <section className="sales-summary" aria-label={title}>
      <h2 className="h6">{title}</h2>
      <dl>
        <div>
          <dt>Ventas</dt>
          <dd>{formatPrice(summary.income)}</dd>
        </div>
        <div>
          <dt>Gastos</dt>
          <dd>{formatPrice(summary.expenses)}</dd>
        </div>
        <div>
          <dt>Ganancias</dt>
          <dd>{formatPrice(summary.profit)}</dd>
        </div>
        <div>
          <dt>Pedidos</dt>
          <dd>{summary.orders}</dd>
        </div>
      </dl>
    </section>
  );
}
