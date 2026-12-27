import { useEffect, useState } from 'react';
import { Alert, Button, Form, Spinner } from 'react-bootstrap';
import { Link, Navigate, useParams } from 'react-router';
import ChoiceGroupFields from '../components/ChoiceGroupFields';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import ProductFormFields from '../components/ProductFormFields';
import ProductPhotoField from '../components/ProductPhotoField';
import useSaveProduct from '../hooks/useSaveProduct';
import { ApiError } from '../services/httpClient';
import { createCombo, getAdminProduct, getAdminProducts, updateCombo } from '../services/productService';
import { formatPrice } from '../utils/format';
import { parsePrice, validateCombo } from '../utils/productValidation';
import NotFoundPage from './NotFoundPage';

// New kombo (/admin/combos/new) or change of a kombo (/admin/combos/:id) by the administrator: its data, its choice
// groups (slots where the customer chooses the products, for example the drink; a group with a single option works as
// a fixed product) and its picture. A new kombo starts with the groups Hamburguesa, Acompañamiento and Bebida (every
// drink), which can be changed, removed or added to. The administrator writes the price; the sum of the prices of the
// default products is shown as a reference.
export default function ComboFormPage() {
  const { id } = useParams();
  const [state, setState] = useState({ key: null, combo: null, products: null, error: null });
  const [attempt, setAttempt] = useState(0);
  const key = `${id}-${attempt}`;

  useEffect(() => {
    let cancelled = false;
    Promise.all([id ? getAdminProduct(id) : null, getAdminProducts({ active: true, combo: false, size: 100 })])
      .then(([combo, page]) => !cancelled && setState({ key, combo, products: page.content, error: null }))
      .catch((error) => !cancelled && setState({ key, combo: null, products: null, error }));
    return () => {
      cancelled = true;
    };
  }, [id, key]);

  if (state.key !== key) {
    return <LoadingState label="Cargando…" />;
  }
  if (state.error instanceof ApiError && state.error.status === 404) {
    return <NotFoundPage />;
  }
  if (state.error) {
    return <ErrorState message="No hemos podido cargar el kombo." onRetry={() => setAttempt((n) => n + 1)} />;
  }
  // A product that is not a kombo is changed in its own form
  if (state.combo && !state.combo.combo) {
    return <Navigate to={`/admin/products/${state.combo.id}`} replace />;
  }
  return <ComboForm key={key} combo={state.combo} products={state.products} />;
}

function formOf(combo) {
  return {
    name: combo?.name ?? '',
    price: combo ? Number(combo.price).toFixed(2).replace('.', ',') : '',
    description: combo?.description ?? '',
    choiceGroups: combo
      ? combo.choiceGroups.map((group) => ({
          name: group.name,
          numberOfChoices: String(group.numberOfChoices),
          allDrinks: group.allDrinks,
          optionIds: group.allDrinks ? [] : group.options.map((option) => String(option.id)),
          defaultProductId: String(group.defaultProduct.id),
        }))
      : DEFAULT_GROUPS,
  };
}

const NEW_GROUP = { name: '', numberOfChoices: '1', allDrinks: false, optionIds: [], defaultProductId: '' };

// Groups of a new kombo: a burger, a side and any drink, whose options the administrator chooses
const DEFAULT_GROUPS = [
  { ...NEW_GROUP, name: 'Hamburguesa' },
  { ...NEW_GROUP, name: 'Acompañamiento' },
  { ...NEW_GROUP, name: 'Bebida', allDrinks: true },
];

function ComboForm({ combo, products }) {
  const [form, setForm] = useState(() => formOf(combo));
  const [errors, setErrors] = useState({});
  const [file, setFile] = useState(null);
  const [fileError, setFileError] = useState(null);
  const { save, saving, error } = useSaveProduct((savedId) => `/admin/combos/${savedId}`);
  // The active drinks, the options of a "Todas las bebidas" group
  const drinks = products.filter((product) => product.category === 'Drinks');
  const prices = Object.fromEntries(products.map((product) => [String(product.id), Number(product.price)]));
  const sum = form.choiceGroups.reduce(
    (total, group) => total + (prices[group.defaultProductId] ?? 0) * (Number(group.numberOfChoices) || 0),
    0,
  );

  function changeField(field) {
    return (event) => setForm((current) => ({ ...current, [field]: event.target.value }));
  }

  function changeGroup(index, group) {
    setForm((current) => ({
      ...current,
      choiceGroups: current.choiceGroups.map((item, i) => (i === index ? group : item)),
    }));
  }

  function addGroup() {
    setForm((current) => ({ ...current, choiceGroups: [...current.choiceGroups, NEW_GROUP] }));
  }

  function removeGroup(index) {
    setForm((current) => ({ ...current, choiceGroups: current.choiceGroups.filter((_, i) => i !== index) }));
  }

  function handleSubmit(event) {
    event.preventDefault();
    const formErrors = validateCombo(form);
    setErrors(formErrors);
    if (Object.keys(formErrors).length > 0 || fileError) {
      return;
    }
    const request = {
      name: form.name.trim(),
      price: parsePrice(form.price),
      description: form.description.trim(),
      choiceGroups: form.choiceGroups.map((group) => ({
        name: group.name.trim(),
        numberOfChoices: Number(group.numberOfChoices),
        allDrinks: group.allDrinks,
        optionIds: group.allDrinks ? [] : group.optionIds.map(Number),
        defaultProductId: Number(group.defaultProductId),
      })),
    };
    void save(() => (combo ? updateCombo(combo.id, request) : createCombo(request)), file);
  }

  const title = combo ? `Modificar ${combo.name}` : 'Nuevo kombo';
  return (
    <section className="panel" aria-labelledby="combo-form-title">
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
        <h1 id="combo-form-title" className="page-title mb-0">{title}</h1>
        <Button as={Link} to="/admin/products" variant="outline-ink">
          Volver a productos
        </Button>
      </div>
      {combo && !combo.active && <Alert variant="secondary">Este kombo está desactivado: no sale en la carta.</Alert>}
      {error && <Alert variant="danger">{error}</Alert>}
      <Form noValidate onSubmit={handleSubmit} aria-labelledby="combo-form-title">
        <ProductFormFields form={form} errors={errors} onChange={changeField} />
        <fieldset className="mb-4">
          <legend className="form-label fs-6 mb-1">Grupos de elección</legend>
          <p className="text-secondary small mb-2">
            Lo que lleva el kombo. El cliente elige en cada grupo entre sus opciones, con la predeterminada ya
            elegida; un grupo con una sola opción no se puede cambiar. Un kombo tiene al menos 2 productos.
          </p>
          {form.choiceGroups.map((group, index) => (
            <ChoiceGroupFields
              key={index}
              index={index}
              group={group}
              products={products}
              drinks={drinks}
              onChange={(changed) => changeGroup(index, changed)}
              onRemove={() => removeGroup(index)}
            />
          ))}
          {errors.choiceGroups && <p className="text-danger small mb-2">{errors.choiceGroups}</p>}
          <Button variant="outline-ink" size="sm" onClick={addGroup}>
            Añadir grupo de elección
          </Button>
          <p className="small text-secondary mt-2 mb-0">
            Suma de los productos predeterminados por separado: <strong>{formatPrice(sum)}</strong>
          </p>
        </fieldset>
        <ProductPhotoField
          product={combo}
          error={fileError}
          onChange={(chosen, chosenError) => {
            setFile(chosen);
            setFileError(chosenError);
          }}
        />
        <Button type="submit" variant="primary" disabled={saving}>
          {saving && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
          Guardar
        </Button>
      </Form>
    </section>
  );
}
