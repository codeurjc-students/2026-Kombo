import { useCallback, useEffect, useState } from 'react';
import { Alert, Badge, Button, Form, Spinner, Table } from 'react-bootstrap';
import { Link } from 'react-router';
import DeleteIngredientModal from '../components/DeleteIngredientModal';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import usePagedList from '../hooks/usePagedList';
import { getIngredientPage, updateIngredientStock } from '../services/ingredientService';
import { validateAmount } from '../utils/ingredientValidation';

// The stock changes with every order: the list is read again every 30 seconds
export const REFRESH_MS = 30000;

// 'out' when nothing is left, 'low' when the stock is below the alert limit, 'ok' otherwise
function stockLevel(ingredient) {
  if (ingredient.stock === 0) {
    return 'out';
  }
  return ingredient.lowStock ? 'low' : 'ok';
}

// Low stock: a soft orange shade; out of stock: red
const STOCK_ROW_CLASS = { out: 'stock-out', low: 'stock-low', ok: undefined };
const STOCK_NAME_CLASS = { out: 'text-danger fw-semibold', low: 'stock-low-name fw-semibold', ok: undefined };

// Inventory of ingredients, only for the administrator: the stock left of each ingredient (it goes down with every
// order and can be written here), in orange when it is below the alert limit and in red when it ran out. The administrator adds, changes and
// deletes ingredients. When an ingredient runs out, the products that use it leave the menu until there is stock.
export default function AdminIngredientsPage() {
  // A new version mounts the list again, so it is read again from the first page (after deleting an ingredient)
  const [version, setVersion] = useState(0);
  const [deleting, setDeleting] = useState(null);
  const [result, setResult] = useState(null);

  function handleDeleted(ingredient) {
    setDeleting(null);
    setResult({ variant: 'success', text: `Se ha eliminado ${ingredient.name}.` });
    setVersion((current) => current + 1);
  }

  return (
    <section className="panel" aria-labelledby="ingredients-title">
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
        <h1 id="ingredients-title" className="page-title mb-0">Inventario</h1>
        <Button as={Link} to="/admin/ingredients/new" variant="primary">
          Añadir ingrediente
        </Button>
      </div>
      <p className="text-secondary">
        El stock baja con cada pedido. Los ingredientes por debajo de su umbral de alerta salen en naranja y los
        agotados en rojo; si uno se acaba, los productos que lo llevan dejan de salir en la carta hasta que se añada
        stock.
      </p>
      {result && <Alert variant={result.variant}>{result.text}</Alert>}
      <IngredientList key={version} onDelete={setDeleting} onResult={setResult} />
      {deleting && (
        <DeleteIngredientModal
          ingredient={deleting}
          onCancel={() => setDeleting(null)}
          onDeleted={handleDeleted}
        />
      )}
    </section>
  );
}

function IngredientList({ onDelete, onResult }) {
  const fetchPage = useCallback((page) => getIngredientPage({ page }), []);
  const { items, pageInfo, loading, error, hasMore, loadMore, retry, refresh } = usePagedList(fetchPage);
  // Ingredients saved on this page, shown instead of the loaded ones until the list is read again
  const [saved, setSaved] = useState({ items: null, byId: {} });

  // Automatic reload of the first page, so the stock follows the orders
  useEffect(() => {
    const timer = setInterval(refresh, REFRESH_MS);
    return () => clearInterval(timer);
  }, [refresh]);

  function handleSaved(ingredient) {
    setSaved((current) => ({
      items,
      byId: { ...(current.items === items ? current.byId : {}), [ingredient.id]: ingredient },
    }));
    onResult({ variant: 'success', text: `Stock de ${ingredient.name} actualizado: ${ingredient.stock} ${ingredient.unit}.` });
  }

  const ingredients = items.map((item) => (saved.items === items ? saved.byId[item.id] : null) ?? item);

  return (
    <>
      {error && <ErrorState message="No hemos podido cargar el inventario." onRetry={retry} />}
      {loading && !pageInfo && <LoadingState label="Cargando inventario…" />}
      {pageInfo && ingredients.length === 0 && <p className="text-secondary">Todavía no hay ingredientes.</p>}
      {pageInfo && ingredients.length > 0 && (
        <Table responsive hover className="align-middle mb-3 stacked-table inventory-table">
          <thead>
            <tr>
              <th scope="col">Ingrediente</th>
              <th scope="col">Stock restante</th>
              <th scope="col">Umbral de alerta</th>
              <th scope="col">Acciones</th>
            </tr>
          </thead>
          <tbody>
            {ingredients.map((ingredient) => (
              <tr
                key={ingredient.id}
                className={STOCK_ROW_CLASS[stockLevel(ingredient)]}
                data-testid={`ingredient-${ingredient.id}`}
              >
                <td data-label="Ingrediente">
                  <span className={STOCK_NAME_CLASS[stockLevel(ingredient)]}>{ingredient.name}</span>
                  {stockLevel(ingredient) !== 'ok' && (
                    <Badge bg={stockLevel(ingredient) === 'out' ? 'danger' : 'warning'} className="ms-2 stock-badge">
                      {stockLevel(ingredient) === 'out' ? 'Agotado' : 'Stock bajo'}
                    </Badge>
                  )}
                </td>
                <td data-label="Stock restante">
                  <StockField
                    ingredient={ingredient}
                    onSaved={handleSaved}
                    onError={() =>
                      onResult({
                        variant: 'danger',
                        text: `No hemos podido guardar el stock de ${ingredient.name}. Inténtalo de nuevo.`,
                      })
                    }
                  />
                </td>
                <td data-label="Umbral de alerta">
                  {ingredient.alertLimit} {ingredient.unit}
                </td>
                <td data-label="Acciones">
                  <div className="d-flex flex-wrap gap-2">
                    <Button
                      as={Link}
                      to={`/admin/ingredients/${ingredient.id}`}
                      variant="outline-ink"
                      size="sm"
                      aria-label={`Modificar ${ingredient.name}`}
                    >
                      Modificar
                    </Button>
                    <Button
                      variant="outline-danger"
                      size="sm"
                      onClick={() => onDelete(ingredient)}
                      aria-label={`Eliminar ${ingredient.name}`}
                    >
                      Eliminar
                    </Button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </Table>
      )}
      {hasMore && (
        <Button variant="outline-ink" onClick={loadMore} disabled={loading}>
          {loading ? 'Cargando…' : 'Más resultados'}
        </Button>
      )}
    </>
  );
}

// The stock left, which the administrator can write. While it is not being edited (draft null) it shows the stock
// read from the server, so it follows the orders; Escape gives up the change.
function StockField({ ingredient, onSaved, onError }) {
  const [draft, setDraft] = useState(null);
  const [invalid, setInvalid] = useState(null);
  const [saving, setSaving] = useState(false);
  const value = draft ?? String(ingredient.stock);
  const changed = draft !== null && draft.trim() !== String(ingredient.stock);

  async function handleSubmit(event) {
    event.preventDefault();
    const error = validateAmount(value);
    setInvalid(error);
    if (error || !changed) {
      return;
    }
    setSaving(true);
    try {
      const saved = await updateIngredientStock(ingredient.id, Number(value.trim()));
      setDraft(null);
      onSaved(saved);
    } catch {
      onError();
    } finally {
      setSaving(false);
    }
  }

  function cancel() {
    setDraft(null);
    setInvalid(null);
  }

  return (
    <Form noValidate onSubmit={handleSubmit} className="stock-field">
      <div className="d-flex align-items-center gap-2">
        <Form.Control
          type="number"
          min={0}
          step={1}
          inputMode="numeric"
          size="sm"
          className="stock-input"
          value={value}
          onChange={(event) => setDraft(event.target.value)}
          onKeyDown={(event) => event.key === 'Escape' && cancel()}
          isInvalid={Boolean(invalid)}
          aria-label={`Stock restante de ${ingredient.name}`}
          aria-describedby={invalid ? `stock-error-${ingredient.id}` : undefined}
        />
        <span className="stock-unit text-secondary small">{ingredient.unit}</span>
        <Button type="submit" variant="outline-ink" size="sm" disabled={!changed || saving}>
          {saving && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
          Guardar
        </Button>
      </div>
      {invalid && (
        <div id={`stock-error-${ingredient.id}`} className="invalid-feedback d-block">
          {invalid}
        </div>
      )}
    </Form>
  );
}
