import { useState } from 'react';
import { Button, Spinner } from 'react-bootstrap';
import { Link } from 'react-router';
import useAddToCart from '../hooks/useAddToCart';
import { CATEGORY_LABELS, getProduct, productImageUrl } from '../services/productService';
import { formatPrice } from '../utils/format';
import ProductCustomizer from './ProductCustomizer';

// A product of the menu. "Añadir" opens the screen to choose its size and, for a kombo, its products; a product
// without anything to choose (a burger or a dessert) is added at once. The rest of the card opens the detail.
export default function ProductCard({ product }) {
  const [imageFailed, setImageFailed] = useState(false);
  const [state, setState] = useState({ working: false, added: false, detail: null, error: false });
  const addToCart = useAddToCart();
  const category = CATEGORY_LABELS[product.category];

  async function handleAdd() {
    setState((current) => ({ ...current, working: true, error: false }));
    try {
      if (product.customizable || product.sizes?.length > 0) {
        const detail = await getProduct(product.id);
        setState((current) => ({ ...current, working: false, detail }));
      } else {
        await addToCart({ productId: product.id, quantity: 1, size: null, choices: [] });
        setState((current) => ({ ...current, working: false, added: true }));
      }
    } catch {
      setState((current) => ({ ...current, working: false, error: true }));
    }
  }

  return (
    <article className="product-card" aria-labelledby={`product-${product.id}`}>
      <div className="product-media">
        {imageFailed ? (
          <div className="fallback" aria-hidden="true">
            <img src="/logo-icon.png" alt="" />
          </div>
        ) : (
          <img
            src={productImageUrl(product.id)}
            alt={product.name}
            loading="lazy"
            onError={() => setImageFailed(true)}
          />
        )}
        {category && <span className="product-category">{category}</span>}
      </div>
      <div className="product-body">
        <h3 id={`product-${product.id}`}>
          {/* The link covers the whole card (stretched-link), so any part of it opens the detail */}
          <Link to={`/products/${product.id}`} className="stretched-link">
            {product.name}
          </Link>
        </h3>
        <p>{product.description}</p>
        <div className="d-flex align-items-center justify-content-between gap-2">
          <span className="product-price">{formatPrice(product.price)}</span>
          <Button
            variant="outline-ink"
            size="sm"
            className="product-card-action"
            onClick={handleAdd}
            disabled={state.working}
            aria-label={`Añadir ${product.name} al carrito`}
          >
            {state.working && <Spinner animation="border" size="sm" className="me-1" aria-hidden="true" />}
            {state.error ? 'Reintentar' : state.added ? 'Añadido ✓' : 'Añadir'}
          </Button>
        </div>
      </div>
      {state.detail && (
        <ProductCustomizer
          product={state.detail}
          onClose={() => setState((current) => ({ ...current, detail: null }))}
          onAdded={() => setState((current) => ({ ...current, detail: null, added: true }))}
        />
      )}
    </article>
  );
}
