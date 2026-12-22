import { useEffect, useState } from 'react';
import { Alert, Button, Col, Form, Row, Spinner } from 'react-bootstrap';
import { Link, useNavigate, useParams } from 'react-router';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import { ApiError } from '../services/httpClient';
import { createIngredient, getIngredient, updateIngredient } from '../services/ingredientService';
import { parseCost, validateIngredient } from '../utils/ingredientValidation';
import NotFoundPage from './NotFoundPage';

const EMPTY_INGREDIENT = { name: '', unit: 'unidades', stock: '0', alertLimit: '0', unitCost: '0' };

// Units suggested in the form; any other can be written
const UNITS = ['unidades', 'g', 'kg', 'ml', 'l', 'lonchas'];

// The administrator adds an ingredient to the inventory (/admin/ingredients/new) or changes one
// (/admin/ingredients/:id): name, unit, stock left, alert limit and cost. Ingredients have no picture.
export default function IngredientFormPage() {
  const { id } = useParams();
  const editing = id !== undefined;
  const [state, setState] = useState({ id: null, form: null, error: null });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!editing) {
      return undefined;
    }
    let cancelled = false;
    getIngredient(id)
      .then((ingredient) => !cancelled && setState({ id, form: toForm(ingredient), error: null }))
      .catch((error) => !cancelled && setState({ id, form: null, error }));
    return () => {
      cancelled = true;
    };
  }, [editing, id, attempt]);

  if (!editing) {
    return <IngredientForm initial={EMPTY_INGREDIENT} />;
  }
  if (state.error instanceof ApiError && state.error.status === 404) {
    return <NotFoundPage />;
  }
  if (state.error) {
    return (
      <ErrorState message="No hemos podido cargar el ingrediente." onRetry={() => setAttempt((n) => n + 1)} />
    );
  }
  if (state.id !== id || !state.form) {
    return <LoadingState label="Cargando ingrediente…" />;
  }
  return <IngredientForm key={id} id={id} initial={state.form} />;
}

function IngredientForm({ id, initial }) {
  const navigate = useNavigate();
  const [form, setForm] = useState(initial);
  const [errors, setErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const title = id ? 'Modificar ingrediente' : 'Añadir ingrediente';

  function changeField(field) {
    return (event) => setForm((current) => ({ ...current, [field]: event.target.value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    const formErrors = validateIngredient(form);
    setErrors(formErrors);
    setError(null);
    if (Object.keys(formErrors).length > 0) {
      return;
    }
    const ingredient = {
      name: form.name.trim(),
      unit: form.unit.trim(),
      stock: Number(form.stock.trim()),
      alertLimit: Number(form.alertLimit.trim()),
      unitCost: parseCost(form.unitCost),
    };
    setSaving(true);
    try {
      const saved = id ? await updateIngredient(id, ingredient) : await createIngredient(ingredient);
      const text = id ? `Se ha modificado ${saved.name}.` : `Se ha añadido ${saved.name} al inventario.`;
      await navigate('/admin/ingredients', { state: { message: text } });
    } catch (err) {
      setError(
        err instanceof ApiError && err.status === 400
          ? 'Revisa los datos del formulario: hay algún campo que no es válido.'
          : 'No hemos podido guardar el ingrediente. Inténtalo de nuevo.',
      );
      setSaving(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="ingredient-form-title">
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
        <h1 id="ingredient-form-title" className="page-title mb-0">{title}</h1>
        <Button as={Link} to="/admin/ingredients" variant="outline-ink">
          Volver al inventario
        </Button>
      </div>
      {error && <Alert variant="danger">{error}</Alert>}
      <Form noValidate onSubmit={handleSubmit} aria-labelledby="ingredient-form-title">
        <Row className="g-3">
          <Col md={8}>
            <Field id="ingredient-name" label="Nombre" value={form.name} onChange={changeField('name')}
              error={errors.name} autoComplete="off" />
          </Col>
          <Col md={4}>
            <Field id="ingredient-unit" label="Unidad" value={form.unit} onChange={changeField('unit')}
              error={errors.unit} list="ingredient-units" autoComplete="off" />
            <datalist id="ingredient-units">
              {UNITS.map((unit) => (
                <option key={unit} value={unit} />
              ))}
            </datalist>
          </Col>
          <Col md={6}>
            <Field id="ingredient-stock" label="Stock restante" type="number" min={0} step={1}
              inputMode="numeric" value={form.stock} onChange={changeField('stock')} error={errors.stock} />
          </Col>
          <Col md={6}>
            <Field id="ingredient-alert-limit" label="Umbral de alerta" type="number" min={0} step={1}
              inputMode="numeric" value={form.alertLimit} onChange={changeField('alertLimit')}
              error={errors.alertLimit} help="Por debajo de esta cantidad el ingrediente sale en rojo." />
          </Col>
          <Col md={6}>
            <Field id="ingredient-unit-cost" label="Coste por unidad (€)" inputMode="decimal" autoComplete="off"
              value={form.unitCost} onChange={changeField('unitCost')} error={errors.unitCost}
              help={`Lo que cuesta cada ${form.unit.trim() || 'unidad'}, hasta 4 decimales. Se usa para los gastos.`} />
          </Col>
        </Row>
        <Button type="submit" variant="primary" className="mt-3" disabled={saving}>
          {saving && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
          {id ? 'Guardar cambios' : 'Añadir ingrediente'}
        </Button>
      </Form>
    </section>
  );
}

function Field({ id, label, error, help, ...input }) {
  return (
    <Form.Group controlId={id}>
      <Form.Label>{label}</Form.Label>
      <Form.Control {...input} isInvalid={Boolean(error)} />
      <Form.Control.Feedback type="invalid">{error}</Form.Control.Feedback>
      {help && <Form.Text className="text-secondary">{help}</Form.Text>}
    </Form.Group>
  );
}

function toForm(ingredient) {
  return {
    name: ingredient.name,
    unit: ingredient.unit,
    stock: String(ingredient.stock),
    alertLimit: String(ingredient.alertLimit),
    unitCost: String(ingredient.unitCost).replace('.', ','),
  };
}
