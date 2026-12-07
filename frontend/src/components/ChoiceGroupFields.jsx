import { useState } from 'react';
import { Button, Form } from 'react-bootstrap';
import { normalizeForSearch } from '../utils/format';

// A slot (choice group) of the form of a kombo: its name, how many products the customer chooses, its options (a
// search box and a list of checkboxes with the active products that are not kombos, or "Todas las bebidas"; a single
// option works as a fixed product) and the default product among the options. group has the values as text; onChange receives the changed group.
export default function ChoiceGroupFields({ index, group, products, drinks, onChange, onRemove }) {
  const [query, setQuery] = useState('');
  const number = index + 1;
  const visible = products.filter((product) => normalizeForSearch(product.name).includes(normalizeForSearch(query)));
  const defaultOptions = group.allDrinks
    ? drinks
    : products.filter((product) => group.optionIds.includes(String(product.id)));

  function change(field, value) {
    onChange({ ...group, [field]: value });
  }

  function toggleOption(id, checked) {
    const optionIds = checked ? [...group.optionIds, id] : group.optionIds.filter((option) => option !== id);
    // The default product must stay one of the options: the first one checked until another one is chosen
    const defaultProductId = optionIds.includes(group.defaultProductId) ? group.defaultProductId : (optionIds[0] ?? '');
    onChange({ ...group, optionIds, defaultProductId });
  }

  return (
    <fieldset className="choice-group" aria-label={`Grupo de elección ${number}`}>
      <div className="d-flex flex-wrap gap-2 align-items-end mb-2">
        <Form.Group className="flex-grow-1" controlId={`group-${index}-name`}>
          <Form.Label>Nombre del grupo {number}</Form.Label>
          <Form.Control
            value={group.name}
            maxLength={50}
            placeholder="Por ejemplo, Bebida"
            onChange={(event) => change('name', event.target.value)}
          />
        </Form.Group>
        <Form.Group controlId={`group-${index}-choices`}>
          <Form.Label>Productos del grupo {number}</Form.Label>
          <Form.Control
            className="quantity-input"
            type="number"
            min={1}
            max={5}
            value={group.numberOfChoices}
            onChange={(event) => change('numberOfChoices', event.target.value)}
          />
        </Form.Group>
        <Button variant="outline-ink" size="sm" onClick={onRemove} aria-label={`Quitar el grupo ${number}`}>
          Quitar grupo
        </Button>
      </div>
      <Form.Check
        id={`group-${index}-all-drinks`}
        className="mb-2"
        label="Todas las bebidas (también las que se creen más tarde)"
        checked={group.allDrinks}
        onChange={(event) =>
          onChange({ ...group, allDrinks: event.target.checked, optionIds: [], defaultProductId: '' })
        }
      />
      {!group.allDrinks && (
        <div className="mb-2">
          <Form.Control
            size="sm"
            className="mb-1"
            aria-label={`Buscar productos del grupo ${number}`}
            placeholder="Busca un producto"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <div className="choice-options" role="group" aria-label={`Opciones del grupo ${number}`}>
            {visible.length === 0 && <span className="small text-secondary">Sin resultados</span>}
            {visible.map((product) => (
              <Form.Check
                key={product.id}
                id={`group-${index}-option-${product.id}`}
                label={product.name}
                checked={group.optionIds.includes(String(product.id))}
                onChange={(event) => toggleOption(String(product.id), event.target.checked)}
              />
            ))}
          </div>
        </div>
      )}
      <Form.Group controlId={`group-${index}-default`}>
        <Form.Label>Predeterminado del grupo {number}</Form.Label>
        <Form.Select value={group.defaultProductId} onChange={(event) => change('defaultProductId', event.target.value)}>
          <option value="">Elige el producto predeterminado</option>
          {defaultOptions.map((product) => (
            <option key={product.id} value={String(product.id)}>
              {product.name}
            </option>
          ))}
        </Form.Select>
      </Form.Group>
    </fieldset>
  );
}
