import { Form } from 'react-bootstrap';

// Switch of the inventories (administrator and employees) that shows only the ingredients that ran out or are
// below their alert limit
export default function LowStockSwitch({ checked, onChange }) {
  return (
    <Form.Check
      type="switch"
      role="switch"
      id="low-stock-only"
      className="mb-3"
      label="Ver solo los agotados y con stock bajo"
      checked={checked}
      onChange={(event) => onChange(event.target.checked)}
    />
  );
}
