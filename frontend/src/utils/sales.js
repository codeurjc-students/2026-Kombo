// Data of the sales charts of the administrator. The dates are texts (yyyy-mm-dd), as in the REST API.

// Colours of the 5 best-selling products, checked to be told apart by colour-blind people when they are stacked in
// this order
export const PRODUCT_COLORS = ['#cf4517', '#2a78d6', '#1baf7a', '#eda100', '#7a4fc0'];

// Hours always shown in the charts by hour, also without sales; the others only when they have sales
const FIRST_HOUR = 12;
const LAST_HOUR = 23;

// Days until which the charts have the name of the day of the week, and the most days of a period
const NAMED_DAYS = 7;
const MAX_DAYS = 365;

const weekday = new Intl.DateTimeFormat('es-ES', { weekday: 'long' });
const shortDate = new Intl.DateTimeFormat('es-ES', { day: 'numeric', month: 'short' });
const longDate = new Intl.DateTimeFormat('es-ES', { dateStyle: 'long' });

// Periods until today offered by the page
export const PRESETS = [
  { key: 'one-day', label: 'Hace 1 día' },
  { key: 'two-days', label: 'Hace 2 días' },
  { key: 'one-week', label: 'Hace 1 semana' },
  { key: 'one-month', label: 'Hace 1 mes' },
];

// Local date of a Date (toISOString would give the date in UTC)
export function toIsoDate(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${String(date.getDate()).padStart(2, '0')}`;
}

function parseDate(isoDate) {
  const [year, month, day] = isoDate.split('-').map(Number);
  return new Date(year, month - 1, day);
}

export function addDays(isoDate, days) {
  const date = parseDate(isoDate);
  date.setDate(date.getDate() + days);
  return toIsoDate(date);
}

// The 7 days, from Monday to Sunday, of the week of a date
export function weekOf(isoDate) {
  const monday = addDays(isoDate, -((parseDate(isoDate).getDay() + 6) % 7));
  return Array.from({ length: 7 }, (_, index) => addDays(monday, index));
}

// The same day of the month before, or its last day if it is shorter (31 March -> 28 February)
function monthBefore(isoDate) {
  const date = parseDate(isoDate);
  const lastDay = new Date(date.getFullYear(), date.getMonth(), 0);
  return toIsoDate(new Date(lastDay.getFullYear(), lastDay.getMonth(), Math.min(date.getDate(), lastDay.getDate())));
}

// { from, to } of a preset
export function presetPeriod(key, today) {
  const from = {
    'one-day': () => addDays(today, -1),
    'two-days': () => addDays(today, -2),
    'one-week': () => addDays(today, -7),
    'one-month': () => monthBefore(today),
  }[key]();
  return { from, to: today };
}

// Why a period cannot be shown, or null if it is valid
export function periodError({ from, to }, today) {
  if (!from || !to) {
    return 'Elige las dos fechas.';
  }
  if (from > to) {
    return 'La fecha de inicio no puede ser posterior a la de fin.';
  }
  if (to > today) {
    return 'La fecha de fin no puede ser posterior a hoy.';
  }
  if (addDays(from, MAX_DAYS) <= to) {
    return 'Elige como máximo un año.';
  }
  return null;
}

// "14-20 de diciembre de 2026", or a single date if both are the same
export function formatPeriod({ from, to }) {
  return longDate.formatRange(parseDate(from), parseDate(to));
}

// Bars of the charts by hour, one for each hour: { key: 14, label: '14 h' }
export function hourSlots(report) {
  const hours = report.sales.map((point) => point.hour);
  const first = Math.min(FIRST_HOUR, ...hours);
  const last = Math.max(LAST_HOUR, ...hours);
  return Array.from({ length: last - first + 1 }, (_, index) => ({
    key: first + index,
    label: `${first + index} h`,
  }));
}

// Bars of the charts by day, one for each day of the period: { key: '2026-12-14', label: 'Lunes' }, or '14 dic' when
// there is more than a week and the names of the days would be repeated
export function daySlots({ from, to }) {
  const days = [];
  for (let day = from; day <= to; day = addDays(day, 1)) {
    days.push(day);
  }
  return days.map((day) => ({ key: day, label: dayLabel(day, days.length <= NAMED_DAYS) }));
}

function dayLabel(day, named) {
  if (!named) {
    return shortDate.format(parseDate(day));
  }
  const name = weekday.format(parseDate(day));
  return name.charAt(0).toUpperCase() + name.slice(1);
}

const slotKey = (point) => point.date ?? point.hour;

// Rows of the sales chart: { label, orders, income }, with 0 in the slots without sales
export function salesRows(report, slots) {
  const points = new Map(report.sales.map((point) => [slotKey(point), point]));
  return slots.map(({ key, label }) => ({
    label,
    orders: points.get(key)?.orders ?? 0,
    income: points.get(key)?.income ?? 0,
  }));
}

// Rows of the products chart: { label, p7: 3, p9: 0 }, with the units of each best-selling product
export function productRows(report, slots) {
  const units = new Map(report.productSales.map((point) => [`${slotKey(point)}|${point.productId}`, point.units]));
  return slots.map(({ key, label }) => {
    const row = { label };
    report.topProducts.forEach(({ productId }) => {
      row[`p${productId}`] = units.get(`${key}|${productId}`) ?? 0;
    });
    return row;
  });
}

// Colour of each product, in the order of the ranking: { productId: colour }
export function productColors(products) {
  return Object.fromEntries(products.map(({ productId }, index) => [productId, PRODUCT_COLORS[index]]));
}
