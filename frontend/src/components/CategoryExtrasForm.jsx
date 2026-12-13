import { useEffect, useState } from 'react';
import { Alert, Button, Form, InputGroup, Spinner } from 'react-bootstrap';
import ErrorState from './ErrorState';
import LoadingState from './LoadingState';
import SearchableSelect from './SearchableSelect';
import { getExtras, replaceExtras } from '../services/productService';
import { parsePrice, validateExtras } from '../utils/productValidation';

// The extras of a category in the settings page: the ingredients that the customer can add to every product of the
// category (for example bacon to the burgers), with the price of each unit, the most units and the quantity of the
// ingredient that each unit uses. Saving replaces every extra of the category.
export default function CategoryExtrasForm({ category, ingredients }) {
  const [extras, setExtras] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [attempt, setAttempt] = useState(0);
  const [saving, setSaving] = useState(false);
  const [result, setResult] = useState(null);
  const units = Object.fromEntries(ingredients.map((ingredient) => [String(ingredient.id), ingredient.unit]));
  const options = ingredients.map((ingredient) => ({ value: ingredient.id, label: ingredient.name }));

  useEffect(() => {
    let cancelled = false;
    getExtras(category.value)
      .then((loaded) => !cancelled && setExtras(loaded.map(toRow)))
      .catch((error) => !cancelled && setLoadError(error));
    return () => {
      cancelled = true;
    };
  }, [category.value, attempt]);

  function change(index, field, value) {
    setExtras((current) => current.map((extra, i) => (i === index ? { ...extra, [field]: value } : extra)));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    const error = validateExtras(extras);
    if (error) {
      setResult({ variant: 'danger', text: error });
      return;
    }
    setSaving(true);
    setResult(null);
    try {
      const saved = await replaceExtras(
        category.value,
        extras.map((extra) => ({
          ingredientId: Number(extra.ingredientId),
          quantity: Number(extra.quantity),
          price: parsePrice(extra.price),
          maxUnits: Number(extra.maxUnits),
        })),
      );
      setExtras(saved.map(toRow));
      setResult({ variant: 'success', text: `Extras de ${category.label.toLowerCase()} guardados.` });
    } catch {
      setResult({ variant: 'danger', text: `No hemos podido guardar los extras de ${category.label.toLowerCase()}.` });
    } finally {
      setSaving(false);
    }
  }

  const title = `Extras de ${category.label.toLowerCase()}`;
  if (loadError) {
    return (
      <ErrorState
        message={`No hemos podido cargar los extras de ${category.label.toLowerCase()}.`}
        onRetry={() => {
          setLoadError(null);
          setAttempt((n) => n + 1);
        }}
      />
    );
  }
  if (!extras) {
    return <LoadingState label="Cargando los extras…" />;
  }
  return (
    <Form onSubmit={handleSubmit} aria-label={title} className="mb-4">
      <h2 className="h5">{title}</h2>
      <p className="small text-secondary mb-2">
        Ingredientes que el cliente puede añadir a cualquier producto de {category.label.toLowerCase()}. Cada unidad
        suma su precio.
      </p>
      {result && <Alert variant={result.variant}>{result.text}</Alert>}
      {extras.length === 0 && <p className="text-secondary small mb-2">Sin extras.</p>}
      {extras.map((extra, index) => (
        <div key={index} className="choice-group extra-row">
          <SearchableSelect
            className="mb-2"
            ariaLabel={`Extra ${index + 1} de ${category.label.toLowerCase()}`}
            placeholder="Elige o escribe un ingrediente"
            options={options}
            value={extra.ingredientId}
            onChange={(ingredientId) => change(index, 'ingredientId', ingredientId)}
          />
          <div className="d-flex flex-wrap align-items-end gap-2">
            <label className="extra-field">
              <span className="small text-secondary">Cantidad {units[extra.ingredientId] ?? ''}</span>
              <Form.Control
                className="quantity-input"
                type="number"
                min={1}
                aria-label={`Cantidad del extra ${index + 1}`}
                value={extra.quantity}
                onChange={(event) => change(index, 'quantity', event.target.value)}
              />
            </label>
            <label className="extra-field">
              <span className="small text-secondary">Precio</span>
              <InputGroup className="price-input">
                <Form.Control
                  aria-label={`Precio del extra ${index + 1}`}
                  inputMode="decimal"
                  value={extra.price}
                  onChange={(event) => change(index, 'price', event.target.value)}
                />
                <InputGroup.Text>€</InputGroup.Text>
              </InputGroup>
            </label>
            <label className="extra-field">
              <span className="small text-secondary">Máximo</span>
              <Form.Control
                className="quantity-input"
                type="number"
                min={1}
                max={10}
                aria-label={`Máximo de unidades del extra ${index + 1}`}
                value={extra.maxUnits}
                onChange={(event) => change(index, 'maxUnits', event.target.value)}
              />
            </label>
            <Button
              variant="outline-ink"
              size="sm"
              className="ms-auto"
              onClick={() => setExtras((current) => current.filter((_, i) => i !== index))}
            >
              Quitar
            </Button>
          </div>
        </div>
      ))}
      <div className="d-flex flex-wrap gap-2">
        <Button
          variant="outline-ink"
          size="sm"
          onClick={() =>
            setExtras((current) => [...current, { ingredientId: '', quantity: '1', price: '0,00', maxUnits: '1' }])
          }
        >
          Añadir extra
        </Button>
        <Button type="submit" variant="primary" size="sm" disabled={saving}>
          {saving && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
          Guardar {title.toLowerCase()}
        </Button>
      </div>
    </Form>
  );
}

// An extra of the server as the values of the form (text)
function toRow(extra) {
  return {
    ingredientId: String(extra.ingredientId),
    quantity: String(extra.quantity),
    price: Number(extra.price).toFixed(2).replace('.', ','),
    maxUnits: String(extra.maxUnits),
  };
}
