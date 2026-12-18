import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Table } from 'react-bootstrap';
import ErrorState from '../components/ErrorState';
import LowStockSwitch from '../components/LowStockSwitch';
import LoadingState from '../components/LoadingState';
import usePagedList from '../hooks/usePagedList';
import { getInventoryPage } from '../services/ingredientService';
import { STOCK_LABELS, STOCK_NAME_CLASS, STOCK_ROW_CLASS, emptyInventoryText, stockLevel } from '../utils/stock';
import { REFRESH_MS } from './AdminIngredientsPage';

// Inventory for the employees, read only: the stock left of each ingredient and its status, in orange when it is
// below the alert limit and in red when it ran out. The ones that ran out come first, then the low ones (the server
// sorts them), and a switch shows only those. It is read again every 30 seconds, so it follows the orders. The
// administrator changes the inventory in AdminIngredientsPage.
export default function InventoryPage() {
  const [lowOnly, setLowOnly] = useState(false);
  const fetchPage = useCallback((page) => getInventoryPage({ page, lowStock: lowOnly }), [lowOnly]);
  const { items: ingredients, pageInfo, loading, error, hasMore, loadMore, retry, refresh } = usePagedList(fetchPage);

  useEffect(() => {
    const timer = setInterval(refresh, REFRESH_MS);
    return () => clearInterval(timer);
  }, [refresh]);

  return (
    <section className="panel" aria-labelledby="inventory-title">
      <h1 id="inventory-title" className="page-title">Inventario</h1>
      <p className="text-secondary">
        Stock restante de cada ingrediente. Baja con cada pedido; primero salen los agotados (en rojo) y después los que
        están por debajo de su umbral de alerta (en naranja). Avisa al administrador para reponerlos.
      </p>
      <LowStockSwitch checked={lowOnly} onChange={setLowOnly} />
      {error && <ErrorState message="No hemos podido cargar el inventario." onRetry={retry} />}
      {loading && !pageInfo && <LoadingState label="Cargando inventario…" />}
      {pageInfo && ingredients.length === 0 && <p className="text-secondary">{emptyInventoryText(lowOnly)}</p>}
      {pageInfo && ingredients.length > 0 && (
        <Table responsive hover className="align-middle mb-3 stacked-table inventory-table">
          <thead>
            <tr>
              <th scope="col">Ingrediente</th>
              <th scope="col">Stock restante</th>
              <th scope="col">Estado</th>
            </tr>
          </thead>
          <tbody>
            {ingredients.map((ingredient) => {
              const level = stockLevel(ingredient);
              return (
                <tr key={ingredient.id} className={STOCK_ROW_CLASS[level]} data-testid={`ingredient-${ingredient.id}`}>
                  <td data-label="Ingrediente">
                    <span className={STOCK_NAME_CLASS[level]}>{ingredient.name}</span>
                  </td>
                  <td data-label="Stock restante">
                    {ingredient.stock} {ingredient.unit}
                  </td>
                  <td data-label="Estado">
                    {level === 'ok' ? (
                      <span className="text-secondary">{STOCK_LABELS.ok}</span>
                    ) : (
                      <Badge bg={level === 'out' ? 'danger' : 'warning'} className="stock-badge">
                        {STOCK_LABELS[level]}
                      </Badge>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </Table>
      )}
      {hasMore && (
        <Button variant="outline-ink" onClick={loadMore} disabled={loading}>
          {loading ? 'Cargando…' : 'Más resultados'}
        </Button>
      )}
    </section>
  );
}
