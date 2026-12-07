import { ToggleButton, ToggleButtonGroup } from 'react-bootstrap';
import { SIZE_LABELS } from '../utils/format';

// Size of a kombo, drink or side. The price of each size is calculated by the server, so it is not shown here: the
// page shows the price of the chosen size.
export default function SizeSelector({ sizes, value, onChange, name = 'size' }) {
  if (!sizes?.length) {
    return null;
  }
  return (
    <fieldset className="size-selector">
      <legend className="product-detail-heading">Tamaño</legend>
      <ToggleButtonGroup type="radio" name={name} value={value} onChange={onChange}>
        {sizes.map((size) => (
          <ToggleButton key={size} id={`${name}-${size}`} value={size} variant="outline-ink">
            {SIZE_LABELS[size] ?? size}
          </ToggleButton>
        ))}
      </ToggleButtonGroup>
    </fieldset>
  );
}
