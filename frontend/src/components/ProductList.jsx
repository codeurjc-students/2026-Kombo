import { useCallback, useState } from 'react';
import { Button, Dropdown, Form, Placeholder } from 'react-bootstrap';
import { CATEGORIES, getProductPage } from '../services/productService';
import ErrorState from './ErrorState';
import ProductCard from './ProductCard';
import useDebouncedValue from '../hooks/useDebouncedValue';
import usePagedList from '../hooks/usePagedList';

// Lists show 10 items and a "Más resultados" button for the next ones
const PAGE_SIZE = 10;

// Time without writing before the search is sent to the REST API
const SEARCH_DELAY_MS = 300;

const CATEGORY_OPTIONS = [{ value: null, label: 'Todo' }, ...CATEGORIES];

// Menu with a category filter, a search by name that shows the products while the user writes, and a "show more"
// button (the REST API returns pages)
export default function ProductList() {
  const [category, setCategory] = useState(null);
  const [search, setSearch] = useState('');
  const query = useDebouncedValue(search.trim(), SEARCH_DELAY_MS);
  const fetchPage = useCallback(
    (page) => getProductPage({ category, search: query, page, size: PAGE_SIZE }),
    [category, query],
  );
  const { items: products, loading, error, hasMore, loadMore, retry } = usePagedList(fetchPage);

  return (
    <section aria-labelledby="menu-title">
      <div className="menu-toolbar">
        <h2 id="menu-title">Nuestra carta</h2>
      </div>
      {/* Large screens: the categories as buttons on the left and the search on the right. Small screens: the
          categories collapse into the "Categorías" drop-down menu, next to the search. */}
      <div className="menu-filters">
        <fieldset className="category-pills d-none d-lg-flex" aria-label="Filtrar por categoría">
          {CATEGORY_OPTIONS.map((item) => (
            <CategoryPill
              key={item.label}
              label={item.label}
              active={category === item.value}
              onClick={() => setCategory(item.value)}
            />
          ))}
        </fieldset>
        <Dropdown className="d-lg-none">
          <Dropdown.Toggle variant="outline-ink" className="category-toggle">
            Categorías
          </Dropdown.Toggle>
          <Dropdown.Menu>
            {CATEGORY_OPTIONS.map((item) => (
              <Dropdown.Item
                key={item.label}
                as="button"
                active={category === item.value}
                onClick={() => setCategory(item.value)}
              >
                {item.label}
              </Dropdown.Item>
            ))}
          </Dropdown.Menu>
        </Dropdown>
        <Form.Control
          type="search"
          className="menu-search"
          placeholder="Buscar en la carta"
          aria-label="Buscar productos"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />
      </div>

      {error && (
        <ErrorState
          message="No hemos podido cargar la carta. Comprueba tu conexión e inténtalo de nuevo."
          onRetry={retry}
        />
      )}

      {!error && !loading && products.length === 0 && (
        <p className="text-secondary py-4">
          {query ? `No hay productos que coincidan con «${query}».` : 'No hay productos en esta categoría todavía.'}
        </p>
      )}

      <div className="product-grid" data-testid="product-grid">
        {products.map((product) => (
          <ProductCard key={product.id} product={product} />
        ))}
        {loading && products.length === 0 && <ProductSkeletons />}
      </div>

      {hasMore && !error && (
        <div className="text-center mt-5">
          <Button variant="outline-ink" size="lg" onClick={loadMore} disabled={loading}>
            {loading ? 'Cargando…' : 'Más resultados'}
          </Button>
        </div>
      )}
    </section>
  );
}

function CategoryPill({ label, active, onClick }) {
  return (
    <button type="button" className="category-pill" aria-pressed={active} onClick={onClick}>
      {label}
    </button>
  );
}

function ProductSkeletons() {
  return Array.from({ length: 4 }, (_, index) => (
    <div key={index} className="product-card" aria-hidden="true">
      <div className="product-media" />
      <Placeholder as="div" animation="glow" className="product-body">
        <Placeholder xs={8} size="lg" /> <Placeholder xs={11} /> <Placeholder xs={6} />
      </Placeholder>
    </div>
  ));
}
