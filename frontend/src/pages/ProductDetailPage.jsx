import { useEffect, useState } from 'react';
import { Alert, Button, Col, Row } from 'react-bootstrap';
import { Link, useParams } from 'react-router';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import ProductCustomizer from '../components/ProductCustomizer';
import SizeSelector from '../components/SizeSelector';
import useAddToCart from '../hooks/useAddToCart';
import useLinePrice from '../hooks/useLinePrice';
import { ApiError } from '../services/httpClient';
import { CATEGORY_LABELS, getProduct, productImageUrl } from '../services/productService';
import NotFoundPage from './NotFoundPage';
import { SIZE_LABELS, formatPrice } from '../utils/format';

// Detail of a product or combo: picture, description, ingredients and, for a combo, its groups (a group with a single
// option is a fixed product), with links to the detail of each product. A product with sizes has a size selector
// with the price of the chosen size (calculated by the server); a kombo is added from its customization screen, where
// the products and the size are chosen.
// State is only set when the request finishes (same approach as usePagedList).
export default function ProductDetailPage() {
  const { id } = useParams();
  const [request, setRequest] = useState({ id, attempt: 0 });
  const [result, setResult] = useState({ request: null, product: null, error: null });

  // Derived state: another product (a link of a combo) starts a new request
  if (request.id !== id) {
    setRequest({ id, attempt: 0 });
  }

  useEffect(() => {
    let cancelled = false;
    getProduct(request.id)
      .then((product) => !cancelled && setResult({ request, product, error: null }))
      .catch((error) => !cancelled && setResult({ request, product: null, error }));
    return () => {
      cancelled = true;
    };
  }, [request]);

  if (result.request !== request) {
    return <LoadingState label="Cargando el producto…" />;
  }
  const { product, error } = result;
  // A product that does not exist (or an id that is not a number) shows the 404 page
  if (error instanceof ApiError && (error.status === 404 || error.status === 400)) {
    return <NotFoundPage />;
  }
  if (error) {
    const retry = () => setRequest((current) => ({ ...current, attempt: current.attempt + 1 }));
    return <ErrorState message="No hemos podido cargar el producto." onRetry={retry} />;
  }
  // The key gives each product its own state (picture error, units added)
  return <ProductDetail key={product.id} product={product} />;
}

function ProductDetail({ product }) {
  const addToCart = useAddToCart();
  const [imageFailed, setImageFailed] = useState(false);
  const [added, setAdded] = useState(null);
  const [customizing, setCustomizing] = useState(false);
  const [addError, setAddError] = useState(null);
  const [size, setSize] = useState(product.sizes?.length ? 'SMALL' : null);
  const { line } = useLinePrice({ productId: product.id, quantity: 1, size, choices: [] });
  const price = product.customizable ? product.price : (line?.unitPrice ?? product.price);

  // Each addition counts the units added, and says which size was added last
  function handleAdded(quote) {
    const addedLine = quote.lines[0];
    setCustomizing(false);
    setAdded((current) => ({ times: (current?.times ?? 0) + 1, size: addedLine?.size ?? null }));
  }

  async function handleAdd() {
    if (product.customizable) {
      setCustomizing(true);
      return;
    }
    setAddError(null);
    try {
      handleAdded(await addToCart({ productId: product.id, quantity: 1, size, choices: [] }));
    } catch {
      setAddError('No hemos podido añadirlo al carrito. Inténtalo de nuevo.');
    }
  }

  const category = CATEGORY_LABELS[product.category];

  return (
    <article className="panel product-detail" aria-labelledby="product-title">
      <Row className="g-4 g-lg-5 align-items-center">
        <Col md={6} className="order-md-2">
          <div className="product-media product-detail-media">
            {imageFailed ? (
              <div className="fallback" aria-hidden="true">
                <img src="/logo-icon.png" alt="" />
              </div>
            ) : (
              <img src={productImageUrl(product.id)} alt={product.name} onError={() => setImageFailed(true)} />
            )}
            {category && <span className="product-category">{category}</span>}
          </div>
        </Col>
        <Col md={6}>
          <Link to="/" className="back-link">← Volver a la carta</Link>
          <h1 id="product-title" className="product-detail-title">{product.name}</h1>
          <p className="product-detail-price" data-testid="product-price">
            {product.customizable && 'Desde '}
            {formatPrice(price)}
          </p>

          <h2 className="product-detail-heading">Descripción</h2>
          <p className="text-secondary">{product.description}</p>

          {product.combo && (
            <>
              <h2 className="product-detail-heading">Incluye</h2>
              <ul className="detail-list" aria-label="Productos del kombo">
                {product.choiceGroups.map((group) => (
                  <li key={group.id}>
                    <span className="detail-quantity">{group.numberOfChoices} ×</span>{' '}
                    {group.options.length === 1 ? (
                      <ProductLink product={group.options[0]} />
                    ) : (
                      <>
                        {group.name} a elegir{' '}
                        <span className="text-secondary">
                          (
                          {group.options.map((option, index) => (
                            <span key={option.id}>
                              {index > 0 && ', '}
                              <ProductLink product={option} />
                            </span>
                          ))}
                          )
                        </span>
                      </>
                    )}
                  </li>
                ))}
              </ul>
            </>
          )}

          <h2 className="product-detail-heading">Ingredientes</h2>
          <ul className="detail-list detail-list-columns" aria-label="Ingredientes">
            {product.ingredients.map((ingredient) => (
              <li key={ingredient.id}>{ingredient.name}</li>
            ))}
          </ul>

          {!product.customizable && (
            <SizeSelector sizes={product.sizes} value={size} onChange={setSize} name={`size-${product.id}`} />
          )}

          <div className="d-flex flex-wrap align-items-center gap-3 mt-4">
            <Button variant="primary" size="lg" onClick={handleAdd}>
              {product.customizable ? 'Elegir y añadir al carrito' : 'Añadir al carrito +'}
            </Button>
          </div>
          {addError && (
            <Alert variant="danger" className="mt-3 mb-0">
              {addError}
            </Alert>
          )}
          {added && (
            <Alert variant="success" className="mt-3 mb-0" role="status">
              {product.name}
              {added.size ? ` (${SIZE_LABELS[added.size]})` : ''} añadido al carrito
              {added.times > 1 ? ` (${added.times} unidades)` : ''}.
            </Alert>
          )}
          {customizing && (
            <ProductCustomizer product={product} onClose={() => setCustomizing(false)} onAdded={handleAdded} />
          )}
        </Col>
      </Row>
    </article>
  );
}

function ProductLink({ product }) {
  return <Link to={`/products/${product.id}`}>{product.name}</Link>;
}
