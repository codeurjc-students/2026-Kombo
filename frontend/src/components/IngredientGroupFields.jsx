import { useState } from 'react';
import { Button, Form, InputGroup } from 'react-bootstrap';
import { normalizeForSearch } from '../utils/format';

// A group of ingredients of the form of a product, for example the syrup of an ice cream: its name, the units included
// in the price, the most units, the price of each unit above the included ones, the quantity of the ingredient that
// each unit uses, its options (a search box and checkboxes with every ingredient) and the default ingredient.
// group has the values as text; onChange receives the changed group.
export default function IngredientGroupFields({ index, group, ingredients, onChange, onRemove }) {
  const [query, setQuery] = useState('');
  const number = index + 1;
  const visible = ingredients.filter((item) => normalizeForSearch(item.name).includes(normalizeForSearch(query)));
  const chosen = ingredients.filter((item) => group.optionIds.includes(String(item.id)));

  function change(field, value) {
    onChange({ ...group, [field]: value });
  }

  function toggleOption(id, checked) {
    const optionIds = checked ? [...group.optionIds, id] : group.optionIds.filter((option) => option !== id);
    // The default ingredient must stay one of the options: the first one checked until another one is chosen
    const defaultIngredientId = optionIds.includes(group.defaultIngredientId)
      ? group.defaultIngredientId
      : (optionIds[0] ?? '');
    onChange({ ...group, optionIds, defaultIngredientId });
  }

  const numberField = (field, label, props) => (
    <Form.Group controlId={`ingredient-group-${index}-${field}`}>
      <Form.Label>{label}</Form.Label>
      <Form.Control
        className="quantity-input"
        type="number"
        value={group[field]}
        onChange={(event) => change(field, event.target.value)}
        {...props}
      />
    </Form.Group>
  );

  return (
    <fieldset className="choice-group" aria-label={`Grupo de ingredientes ${number}`}>
      <div className="d-flex flex-wrap gap-2 align-items-end mb-2">
        <Form.Group className="flex-grow-1" controlId={`ingredient-group-${index}-name`}>
          <Form.Label>Nombre del grupo de ingredientes {number}</Form.Label>
          <Form.Control
            value={group.name}
            maxLength={50}
            placeholder="Por ejemplo, Sirope"
            onChange={(event) => change('name', event.target.value)}
          />
        </Form.Group>
        <Button variant="outline-ink" size="sm" onClick={onRemove} aria-label={`Quitar el grupo de ingredientes ${number}`}>
          Quitar grupo
        </Button>
      </div>
      <div className="d-flex flex-wrap gap-3 mb-2">
        {numberField('includedUnits', 'Incluidas', { min: 0, max: 10 })}
        {numberField('maxUnits', 'Máximo', { min: 1, max: 10 })}
        <Form.Group controlId={`ingredient-group-${index}-extraPrice`}>
          <Form.Label>Precio de cada una de más</Form.Label>
          <InputGroup className="price-input">
            <Form.Control
              value={group.extraPrice}
              inputMode="decimal"
              onChange={(event) => change('extraPrice', event.target.value)}
            />
            <InputGroup.Text>€</InputGroup.Text>
          </InputGroup>
        </Form.Group>
        {numberField('quantity', 'Cantidad de cada una', { min: 1 })}
      </div>
      <Form.Control
        size="sm"
        className="mb-1"
        aria-label={`Buscar ingredientes del grupo ${number}`}
        placeholder="Busca un ingrediente"
        value={query}
        onChange={(event) => setQuery(event.target.value)}
      />
      <div className="choice-options mb-2" role="group" aria-label={`Opciones del grupo de ingredientes ${number}`}>
        {visible.length === 0 && <span className="small text-secondary">Sin resultados</span>}
        {visible.map((item) => (
          <Form.Check
            key={item.id}
            id={`ingredient-group-${index}-option-${item.id}`}
            label={item.name}
            checked={group.optionIds.includes(String(item.id))}
            onChange={(event) => toggleOption(String(item.id), event.target.checked)}
          />
        ))}
      </div>
      <Form.Group controlId={`ingredient-group-${index}-default`}>
        <Form.Label>Predeterminado del grupo de ingredientes {number}</Form.Label>
        <Form.Select
          value={group.defaultIngredientId}
          onChange={(event) => change('defaultIngredientId', event.target.value)}
        >
          <option value="">Elige el ingrediente predeterminado</option>
          {chosen.map((item) => (
            <option key={item.id} value={String(item.id)}>
              {item.name}
            </option>
          ))}
        </Form.Select>
      </Form.Group>
    </fieldset>
  );
}
