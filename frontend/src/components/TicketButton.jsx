import { Button } from 'react-bootstrap';
import { ticketUrl } from '../services/orderService';

const DEFAULT_LABEL = 'Descargar ticket (PDF)';

// Opens the PDF ticket of an order in a new tab, where the browser shows it and can print it or save it. A short
// label (the cards of the dashboard) gets an accessible name with the order number, which starts with the label.
export default function TicketButton({ order, label = DEFAULT_LABEL, size, className }) {
  return (
    <Button
      as="a"
      href={ticketUrl(order)}
      target="_blank"
      rel="noopener noreferrer"
      variant="outline-ink"
      size={size}
      className={className}
      aria-label={label === DEFAULT_LABEL ? undefined : `${label} del pedido nº ${order.orderNumber} (PDF)`}
    >
      {label}
    </Button>
  );
}
