import { lineDetailsText } from '../utils/format';

// Size and chosen products of a line of the cart or of an order, for example
// "Grande · Hamburguesa: Hamburguesa de pollo · Bebida: Agua". Nothing for a line without them (old orders too).
export default function LineDetails({ line, className = 'd-block small text-secondary' }) {
  const text = lineDetailsText(line);
  if (!text) {
    return null;
  }
  return (
    <span className={`line-details ${className}`} data-testid="line-details">
      {text}
    </span>
  );
}
