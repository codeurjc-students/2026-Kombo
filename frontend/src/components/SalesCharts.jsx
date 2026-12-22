import { Table } from 'react-bootstrap';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { formatPrice } from '../utils/format';

const HEIGHT = 280;
const BAR_SIZE = 24;
const MAX_ROWS_WITH_GAP = 40;
const TICK = { fill: 'var(--kombo-slate)', fontSize: 12 };
const GRID = 'var(--kombo-line)';
const euros = new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 });

// Bars with the income of each hour or day. rows: [{ label, orders, income }]
export function SalesChart({ title, slotName, rows }) {
  const empty = rows.every((row) => row.orders === 0);
  return (
    <ChartFigure
      title={title}
      empty={empty}
      table={{
        columns: [slotName, 'Pedidos', 'Ventas'],
        rows: rows.map((row) => [row.label, row.orders, formatPrice(row.income)]),
      }}
    >
      <BarChart data={rows} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
        <CartesianGrid vertical={false} stroke={GRID} />
        <XAxis dataKey="label" tick={TICK} tickLine={false} axisLine={{ stroke: GRID }} />
        <YAxis tick={TICK} tickLine={false} axisLine={false} width={56} tickFormatter={(value) => euros.format(value)} />
        <Tooltip content={<SalesTooltip />} cursor={{ fill: 'var(--kombo-orange-soft)' }} />
        <Bar
          dataKey="income"
          name="Ventas"
          fill="var(--kombo-orange-strong)"
          maxBarSize={BAR_SIZE}
          radius={[4, 4, 0, 0]}
          isAnimationActive={false}
        />
      </BarChart>
    </ChartFigure>
  );
}

function SalesTooltip({ active, payload, label }) {
  if (!active || !payload?.length) {
    return null;
  }
  const { income, orders } = payload[0].payload;
  return (
    <div className="chart-tooltip">
      <strong>{label}</strong>
      <div>{formatPrice(income)}</div>
      <div>{orders} {orders === 1 ? 'pedido' : 'pedidos'}</div>
    </div>
  );
}

// Stacked bars with the units of the best-selling products in each hour or day. rows: [{ label, p7: 3, p9: 0 }],
// products: [{ productId, name, units }], colors: { productId: colour }
export function ProductsChart({ title, slotName, rows, products, colors }) {
  // The key of the chart creates it again with other products: Recharts keeps the order of the first bars
  return (
    <ChartFigure
      title={title}
      empty={products.length === 0}
      table={{
        columns: [slotName, ...products.map((product) => product.name)],
        rows: rows.map((row) => [row.label, ...products.map((product) => row[`p${product.productId}`])]),
      }}
    >
      <BarChart key={products.map((product) => product.productId).join()} data={rows} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
        <CartesianGrid vertical={false} stroke={GRID} />
        <XAxis dataKey="label" tick={TICK} tickLine={false} axisLine={{ stroke: GRID }} />
        <YAxis tick={TICK} tickLine={false} axisLine={false} width={40} allowDecimals={false} />
        <Tooltip content={<ProductsTooltip />} cursor={{ fill: 'var(--kombo-orange-soft)' }} />
        {/* In the order of the ranking, not by name */}
        <Legend itemSorter={null} iconSize={10} formatter={(name) => <span className="chart-legend">{name}</span>} />
        {products.map((product) => (
          <Bar
            key={product.productId}
            dataKey={`p${product.productId}`}
            name={product.name}
            stackId="products"
            fill={colors[product.productId]}
            stroke="var(--kombo-white)"
            // White gap between the products, except when there are so many days that it would hide the bars
            strokeWidth={rows.length > MAX_ROWS_WITH_GAP ? 0 : 1}
            maxBarSize={BAR_SIZE}
            isAnimationActive={false}
          />
        ))}
      </BarChart>
    </ChartFigure>
  );
}

function ProductsTooltip({ active, payload, label }) {
  const sold = (payload ?? []).filter((item) => item.value > 0);
  if (!active || sold.length === 0) {
    return null;
  }
  return (
    <div className="chart-tooltip">
      <strong>{label}</strong>
      {sold.map((item) => (
        <div key={item.dataKey}>
          <span className="chart-swatch" style={{ background: item.color }} aria-hidden="true" />
          {item.name}: {item.value}
        </div>
      ))}
    </div>
  );
}

// A chart with its title and the same data in a table, for whoever cannot see the chart or wants the exact numbers
function ChartFigure({ title, empty, table, children }) {
  return (
    <figure className="sales-chart" aria-label={title}>
      <figcaption className="h6">{title}</figcaption>
      {empty ? (
        <p className="text-secondary mb-0">No hay ventas en este periodo.</p>
      ) : (
        <>
          <ResponsiveContainer width="100%" height={HEIGHT}>
            {children}
          </ResponsiveContainer>
          <details>
            <summary>Ver los datos en una tabla</summary>
            <Table responsive size="sm" className="mb-0">
              <thead>
                <tr>
                  {table.columns.map((column) => (
                    <th key={column} scope="col">{column}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {table.rows.map(([label, ...values]) => (
                  <tr key={label}>
                    <th scope="row">{label}</th>
                    {values.map((value, index) => (
                      <td key={table.columns[index + 1]}>{value}</td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </Table>
          </details>
        </>
      )}
    </figure>
  );
}
