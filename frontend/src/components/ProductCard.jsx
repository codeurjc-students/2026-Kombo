import { useState } from 'react';
import { Button, Spinner } from 'react-bootstrap';
import { Link } from 'react-router';
import { useCart } from '../context/CartContext';
import useAddToCart from '../hooks/useAddToCart';
import { CATEGORY_LABELS, getProduct, productImageUrl } from '../services/productService';
import { formatPrice } from '../utils/format';
import ProductCustomizer from './ProductCustomizer';

// A product of the menu. "Añadir" opens the screen to choose its size and, for a kombo, its products; a product
// without anything to choose (a burger or a dessert) is added at once. Once the product is in the cart, the button
// becomes a counter with the units in the cart (all its sizes and choices): "+" adds one more as "Añadir" does, and
// "−" removes one unit of the last line of the product that was added. The rest of the card opens the detail.
export default function ProductCard({ product }) {
  const [imageFailed, setImageFailed] = useState(false);
  const [state, setState] = useState({ working: false, detail: null, error: false });
  const addToCart = useAddToCart();
  const { items, updateQuantity } = useCart();
  const lines = items.filter((item) => item.product.id === product.id);
  const inCart = lines.reduce((units, item) => units + item.quantity, 0);

  function handleRemove() {
    const last = lines.at(-1);
    updateQuantity(last.key, last.quantity - 1);
  }
  const category = CATEGORY_LABELS[product.category];

  async function handleAdd() {
    setState((current) => ({ ...current, working: true, error: false }));
    try {
      if (product.customizable || product.sizes?.length > 0) {
        const detail = await getProduct(product.id);
        setState((current) => ({ ...current, working: false, detail }));
      } else {
        await addToCart({ productId: product.id, quantity: 1, size: null, choices: [] });
        setState((current) => ({ ...current, working: false }));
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
          {inCart === 0 ? (
            <Button
              variant="outline-ink"
              size="sm"
              className="product-card-action"
              onClick={handleAdd}
              disabled={state.working}
              aria-label={`Añadir ${product.name} al carrito`}
            >
              {state.working && <Spinner animation="border" size="sm" className="me-1" aria-hidden="true" />}
              {state.error ? 'Reintentar' : 'Añadir'}
            </Button>
          ) : (
            <div
              className="product-card-action product-card-counter"
              role="group"
              aria-label={`Unidades de ${product.name} en el carrito`}
            >
              <Button
                variant="outline-ink"
                size="sm"
                onClick={handleRemove}
                aria-label={`Quitar una unidad de ${product.name}`}
              >
                −
              </Button>
              <span>{inCart}</span>
              <Button
                variant="outline-ink"
                size="sm"
                onClick={handleAdd}
                disabled={state.working}
                aria-label={`Añadir ${product.name} al carrito`}
              >
                {state.working && <Spinner animation="border" size="sm" aria-hidden="true" />}
                {!state.working && (state.error ? 'Reintentar' : '+')}
              </Button>
            </div>
          )}
        </div>
      </div>
      {state.detail && (
        <ProductCustomizer
          product={state.detail}
          onClose={() => setState((current) => ({ ...current, detail: null }))}
          onAdded={() => setState((current) => ({ ...current, detail: null }))}
        />
      )}
    </article>
  );
}
