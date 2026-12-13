import { Button, Form } from 'react-bootstrap';
import { groupUnits } from '../utils/customization';
import { formatPrice } from '../utils/format';

// The parts of the customization screen to change the ingredients of a product: the ingredients to remove
// (checkboxes, all checked at first), the extras of its category and its groups of ingredients (a counter in each
// option, up to the most units of the group). detail is the detail of the product; value is the customization
// ({ removed, extras, groups }, see utils/customization) and onChange receives the changed one.
export default function IngredientChoices({ detail, value, onChange }) {
  const ingredients = detail.ingredientsRemovable ? detail.ingredients : [];
  const extras = detail.extras ?? [];
  const groups = detail.ingredientGroups ?? [];

  function toggleIngredient(id, kept) {
    const removed = kept ? value.removed.filter((each) => each !== id) : [...value.removed, id];
    onChange({ ...value, removed });
  }

  function setGroupUnits(group, ingredientId, units) {
    onChange({ ...value, groups: { ...value.groups, [group.id]: { ...value.groups[group.id], [ingredientId]: units } } });
  }

  return (
    <>
      {ingredients.length > 0 && (
        <fieldset className="customizer-section">
          <legend className="customizer-step-title">Ingredientes de {detail.name}</legend>
          <p className="customizer-hint">Quita lo que no quieras.</p>
          <div className="customizer-ingredients" role="group" aria-label={`Ingredientes de ${detail.name}`}>
            {ingredients.map((ingredient) => (
              <Form.Check
                key={ingredient.id}
                id={`ingredient-${detail.id}-${ingredient.id}`}
                label={ingredient.name}
                checked={!value.removed.includes(ingredient.id)}
                onChange={(event) => toggleIngredient(ingredient.id, event.target.checked)}
              />
            ))}
          </div>
        </fieldset>
      )}

      {extras.length > 0 && (
        <fieldset className="customizer-section">
          <legend className="customizer-step-title">Extras de {detail.name}</legend>
          <p className="customizer-hint">Añade lo que quieras. Cada unidad suma su precio.</p>
          <div className="customizer-extras">
            {extras.map((extra) => (
              <Counter
                key={extra.ingredientId}
                name={extra.name}
                detail={`+${formatPrice(extra.price)}`}
                units={value.extras[extra.ingredientId] ?? 0}
                full={(value.extras[extra.ingredientId] ?? 0) >= extra.maxUnits}
                onChange={(units) => onChange({ ...value, extras: { ...value.extras, [extra.ingredientId]: units } })}
              />
            ))}
          </div>
        </fieldset>
      )}

      {groups.map((group) => {
        const chosen = groupUnits(value.groups[group.id]);
        return (
          <fieldset key={group.id} className="customizer-section">
            <legend className="customizer-step-title">{group.name}</legend>
            <p className="customizer-hint">
              {group.includedUnits > 0 && `Incluye ${group.includedUnits}. `}
              {Number(group.extraPrice) > 0 && `Cada una de más: +${formatPrice(group.extraPrice)}. `}
              Llevas {chosen} de {group.maxUnits} como máximo.
            </p>
            <div className="customizer-extras">
              {group.options.map((option) => (
                <Counter
                  key={option.id}
                  name={option.name}
                  detail={option.id === group.defaultIngredient.id ? 'Recomendado' : ''}
                  units={value.groups[group.id]?.[option.id] ?? 0}
                  full={chosen >= group.maxUnits}
                  onChange={(units) => setGroupUnits(group, option.id, units)}
                />
              ))}
            </div>
          </fieldset>
        );
      })}
    </>
  );
}

// An extra or an option of a group: its name, a detail (its price) and a counter
function Counter({ name, detail, units, full, onChange }) {
  return (
    <div className={`customizer-extra${units > 0 ? ' is-chosen' : ''}`}>
      <span className="customizer-option-name">{name}</span>
      {detail && <span className="small text-secondary">{detail}</span>}
      <div className="customizer-counter" role="group" aria-label={`Unidades de ${name}`}>
        <Button variant="outline-ink" size="sm" aria-label={`Quitar ${name}`} disabled={units === 0}
          onClick={() => onChange(units - 1)}>
          −
        </Button>
        <span>{units}</span>
        <Button variant="outline-ink" size="sm" aria-label={`Añadir ${name}`} disabled={full}
          onClick={() => onChange(units + 1)}>
          +
        </Button>
      </div>
    </div>
  );
}
