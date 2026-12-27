import { Alert, Button, Col, Row } from 'react-bootstrap';
import { Link, useLocation } from 'react-router';
import CartRecommendations from '../components/CartRecommendations';
import LineDetails from '../components/LineDetails';
import OrderSummary from '../components/OrderSummary';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { MAX_QUANTITY } from '../context/cartReducer';
import useCartPrices from '../hooks/useCartPrices';
import useSettings from '../hooks/useSettings';
import { formatPrice } from '../utils/format';

// Page of the cart: the cart, also when it is empty, and the recommendations below. They are outside CartContent so the
// section stays on the page (it is not loaded from scratch) when the first product is added to an empty cart.
export default function CartPage() {
  return (
    <>
      <CartContent />
      <CartRecommendations />
    </>
  );
}

// Cart: change the units, remove lines and see the subtotal. Each line shows its size and the products chosen in an
// open kombo; the prices are the ones calculated by the server, which prices the cart again when the page opens.
// The delivery type is chosen in the checkout, so the cart only explains the delivery cost of home deliveries.
function CartContent() {
  const { items, subtotal, updateQuantity, removeItem } = useCart();
  const { user } = useAuth();
  const { settings } = useSettings();
  const priceWarnings = useCartPrices();
  // Warnings of "Repetir pedido" (products no longer on the menu, choices replaced by the default ones)
  const warnings = [...(useLocation().state?.warnings ?? []), ...priceWarnings];
  const warningsAlert = warnings.length > 0 && (
    <Alert variant="warning" data-testid="cart-warnings">
      {warnings.map((warning) => (
        <div key={warning}>{warning}</div>
      ))}
    </Alert>
  );

  if (items.length === 0) {
    return (
      <section className="panel text-center py-5">
        {warningsAlert}
        <h1 className="page-title">Tu carrito está vacío</h1>
        <p className="text-secondary">Añade algo rico desde la carta.</p>
        <Button as={Link} to="/" variant="primary">Ver la carta</Button>
      </section>
    );
  }

  const canOrder = user?.role !== 'ADMIN';

  return (
    <section aria-labelledby="cart-title">
      <h1 id="cart-title" className="page-title">Tu carrito</h1>
      {warningsAlert}
      <Row className="g-4">
        <Col lg={8}>
          <ul className="panel cart-list" aria-label="Productos del carrito">
            {items.map((item) => {
              const { key, product, quantity, unitPrice } = item;
              return (
              <li key={key} className="cart-item">
                <div className="cart-item-name">
                  <Link to={`/products/${product.id}`}>{product.name}</Link>
                  <LineDetails line={item} />
                  <span className="text-secondary small">{formatPrice(unitPrice)} / unidad</span>
                </div>
                <div className="cart-quantity">
                  <Button
                    variant="outline-ink"
                    size="sm"
                    aria-label={`Quitar una unidad de ${product.name}`}
                    onClick={() => updateQuantity(key, quantity - 1)}
                  >
                    −
                  </Button>
                  <input
                    type="number"
                    className="form-control form-control-sm"
                    min={1}
                    max={MAX_QUANTITY}
                    aria-label={`Unidades de ${product.name}`}
                    value={quantity}
                    onChange={(event) => {
                      // An empty field while typing keeps the product; 0 or less is ignored here (use the − or ✕ button)
                      const value = Number(event.target.value);
                      if (value >= 1) {
                        updateQuantity(key, value);
                      }
                    }}
                  />
                  <Button
                    variant="outline-ink"
                    size="sm"
                    aria-label={`Añadir una unidad de ${product.name}`}
                    disabled={quantity >= MAX_QUANTITY}
                    onClick={() => updateQuantity(key, quantity + 1)}
                  >
                    +
                  </Button>
                </div>
                <strong className="cart-line-total">{formatPrice((Math.round(unitPrice * 100) * quantity) / 100)}</strong>
                <Button
                  variant="link"
                  className="cart-remove"
                  aria-label={`Eliminar ${product.name} del carrito`}
                  onClick={() => removeItem(key)}
                >
                  ✕
                </Button>
              </li>
              );
            })}
          </ul>
        </Col>
        <Col lg={4}>
          <OrderSummary subtotal={subtotal}>
            <p className="small text-secondary" data-testid="delivery-note">
              En el siguiente paso eliges si es para comer aquí, para llevar o a domicilio.
              {settings && (
                <>
                  {' '}A domicilio, el envío cuesta {formatPrice(settings.deliveryCost)} y es gratis a partir de{' '}
                  {formatPrice(settings.freeDeliveryThreshold)}.
                </>
              )}
            </p>
            {canOrder ? (
              <Button as={Link} to="/checkout" variant="primary" size="lg" className="w-100">
                Tramitar pedido
              </Button>
            ) : (
              <Alert variant="info" className="mb-0">El administrador no puede hacer pedidos.</Alert>
            )}
          </OrderSummary>
        </Col>
      </Row>
    </section>
  );
}
