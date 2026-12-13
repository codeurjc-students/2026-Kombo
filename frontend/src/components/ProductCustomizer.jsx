import { useState } from 'react';
import { Alert, Button, Modal, Spinner } from 'react-bootstrap';
import IngredientChoices from './IngredientChoices';
import useAddToCart from '../hooks/useAddToCart';
import useQuote from '../hooks/useQuote';
import { MAX_QUANTITY } from '../context/cartReducer';
import { getProduct, productImageUrl } from '../services/productService';
import { canCustomize, customizationRequest, defaultCustomization } from '../utils/customization';
import { SIZE_LABELS, formatPrice } from '../utils/format';

// Units chosen of each option of each group: { groupId: { productId: units } }. A kombo starts with its default
// products: the default of each group as many times as products are chosen in it.
function defaultCounts(groups) {
  return Object.fromEntries(
    groups.map((group) => [group.id, { [group.defaultProduct.id]: group.numberOfChoices }]),
  );
}

function unitsOf(counts) {
  return Object.values(counts).reduce((total, units) => total + units, 0);
}

// Window to choose before adding a product to the cart, made for the customer: a numbered step for each group to
// choose (the options as cards with their picture, the default one already chosen), the products that are always
// included, the size with the price of each one and the units. The button shows the total. A group where several
// products are chosen (for example 4 drinks) has a counter in each option and says how many are left. Every price
// comes from the server. product is the detail of the product (GET /products/{id}): a kombo with its groups, a
// product whose ingredients can be changed (removed, extras and groups of ingredients), or a drink or side with only
// its sizes. In a kombo, the product chosen in a group of one product can be customized too ("Personalizar").
// onAdded receives the quote of the line added to the cart.
export default function ProductCustomizer({ product, onClose, onAdded }) {
  const groups = product.choiceGroups ?? [];
  const sizes = product.sizes ?? [];
  // A group with a single option cannot be changed: it is shown as included
  const fixedGroups = groups.filter((group) => group.options.length === 1);
  const choiceGroups = groups.filter((group) => group.options.length > 1);
  const [counts, setCounts] = useState(() => defaultCounts(groups));
  const [size, setSize] = useState(sizes.length ? 'SMALL' : null);
  const [quantity, setQuantity] = useState(1);
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState(null);
  // The changes of the product itself (null when nothing can be changed, for example a kombo or a drink)
  const [customization, setCustomization] = useState(() =>
    canCustomize(product) ? defaultCustomization(product) : null,
  );
  // The changes of the product chosen in each group of one product of a kombo: { groupId: { detail, value } }
  const [choiceCustomizations, setChoiceCustomizations] = useState({});
  const addToCart = useAddToCart();

  const choices = groups.flatMap((group) =>
    Object.entries(counts[group.id]).flatMap(([productId, units]) =>
      Array.from({ length: units }, () => {
        const changed = choiceCustomizations[group.id];
        return changed && changed.detail.id === Number(productId)
          ? { groupId: group.id, productId: Number(productId), customization: customizationRequest(changed.value) }
          : { groupId: group.id, productId: Number(productId) };
      }),
    ),
  );
  // One line for each size, so the window shows the price of every size
  const base = {
    productId: product.id,
    quantity: 1,
    choices,
    ...(customization ? { customization: customizationRequest(customization) } : {}),
  };
  const { quote } = useQuote(sizes.length ? sizes.map((each) => ({ ...base, size: each })) : [{ ...base, size: null }]);
  const priceOf = (each) => quote?.lines.find((line) => line.size === each)?.unitPrice;
  const unitPrice = priceOf(size) ?? product.price;
  const missing = choiceGroups.filter((group) => unitsOf(counts[group.id]) < group.numberOfChoices);

  function setUnits(group, productId, units) {
    setCounts((current) => ({ ...current, [group.id]: { ...current[group.id], [productId]: units } }));
  }

  // Another product chosen in a group of one product: the changes of the previous one are forgotten
  function choose(group, productId) {
    setCounts((current) => ({ ...current, [group.id]: { [productId]: 1 } }));
    setChoiceCustomizations((current) => {
      const { [group.id]: forgotten, ...rest } = current;
      return forgotten ? rest : current;
    });
  }

  async function handleAdd() {
    setAdding(true);
    setError(null);
    try {
      onAdded(await addToCart({ ...base, quantity, size }));
    } catch {
      setError('No hemos podido añadirlo al carrito. Inténtalo de nuevo.');
      setAdding(false);
    }
  }

  return (
    <Modal show onHide={onClose} centered scrollable size="lg" fullscreen="sm-down" aria-labelledby="customizer-title"
      dialogClassName="customizer">
      <Modal.Header closeButton>
        <div className="customizer-header">
          <ProductPicture product={product} className="customizer-header-picture" />
          <div>
            <Modal.Title id="customizer-title" as="h2" className="h4 mb-1 customizer-title">
              {product.name}
            </Modal.Title>
            <p className="small text-secondary mb-0">
              {choiceGroups.length > 0 || customization
                ? 'Ya viene con lo más pedido. Cambia lo que quieras.'
                : 'Elige el tamaño que prefieras.'}
            </p>
          </div>
        </div>
      </Modal.Header>
      <Modal.Body>
        {error && <Alert variant="danger">{error}</Alert>}

        {customization && <IngredientChoices detail={product} value={customization} onChange={setCustomization} />}

        {fixedGroups.length > 0 && (
          <section className="customizer-section" aria-labelledby="customizer-included">
            <h3 id="customizer-included" className="customizer-step-title">Incluye</h3>
            <ul className="customizer-included">
              {fixedGroups.map((group) => (
                <li key={group.id}>
                  <span aria-hidden="true">✓</span> {group.numberOfChoices > 1 && `${group.numberOfChoices} × `}
                  {group.options[0].name}
                </li>
              ))}
            </ul>
            {fixedGroups.map((group) => (
              <ChoiceCustomization
                key={group.id}
                group={group}
                option={group.options[0]}
                value={choiceCustomizations[group.id]}
                onChange={(changed) => setChoiceCustomizations((current) => ({ ...current, [group.id]: changed }))}
              />
            ))}
          </section>
        )}

        {choiceGroups.map((group, index) => {
          const step = index + 1;
          const chosen = unitsOf(counts[group.id]);
          const many = group.numberOfChoices > 1;
          return (
            <fieldset key={group.id} className="customizer-section">
              <legend className="customizer-step-title">
                <span className="customizer-step" aria-hidden="true">{step}</span> {group.name}
              </legend>
              <p className="customizer-hint">
                {many
                  ? `Elige ${group.numberOfChoices}. Puedes repetir. Llevas ${chosen} de ${group.numberOfChoices}.`
                  : 'Elige 1 opción.'}
              </p>
              <div className="customizer-options">
                {group.options.map((option) =>
                  many ? (
                    <CountOption
                      key={option.id}
                      group={group}
                      option={option}
                      units={counts[group.id][option.id] ?? 0}
                      full={chosen >= group.numberOfChoices}
                      onChange={(units) => setUnits(group, option.id, units)}
                    />
                  ) : (
                    <label key={option.id} className="customizer-option">
                      <input
                        type="radio"
                        className="visually-hidden"
                        name={`group-${group.id}`}
                        checked={(counts[group.id][option.id] ?? 0) > 0}
                        onChange={() => choose(group, option.id)}
                      />
                      <ProductPicture product={option} className="customizer-option-picture" />
                      <span className="customizer-option-name">{option.name}</span>
                      {option.id === group.defaultProduct.id && <span className="customizer-badge">Recomendado</span>}
                      <span className="customizer-check" aria-hidden="true">✓</span>
                    </label>
                  ),
                )}
              </div>
              {!many && (
                <ChoiceCustomization
                  group={group}
                  option={group.options.find((option) => (counts[group.id][option.id] ?? 0) > 0)}
                  value={choiceCustomizations[group.id]}
                  onChange={(changed) => setChoiceCustomizations((current) => ({ ...current, [group.id]: changed }))}
                />
              )}
            </fieldset>
          );
        })}

        {sizes.length > 0 && (
          <fieldset className="customizer-section">
            <legend className="customizer-step-title">
              {choiceGroups.length > 0 && (
                <span className="customizer-step" aria-hidden="true">{choiceGroups.length + 1}</span>
              )}{' '}
              Tamaño
            </legend>
            <div className="customizer-sizes">
              {sizes.map((each) => {
                const extra = priceOf(each) !== undefined && priceOf('SMALL') !== undefined
                  ? Number(priceOf(each)) - Number(priceOf('SMALL'))
                  : null;
                return (
                  <label key={each} className="customizer-option customizer-size">
                    <input
                      type="radio"
                      className="visually-hidden"
                      name={`size-${product.id}`}
                      value={each}
                      checked={size === each}
                      onChange={() => setSize(each)}
                    />
                    <span className="customizer-option-name">{SIZE_LABELS[each] ?? each}</span>
                    <span className="customizer-size-price">
                      {extra === null ? '' : extra > 0 ? `+${formatPrice(extra)}` : 'Sin suplemento'}
                    </span>
                    <span className="customizer-check" aria-hidden="true">✓</span>
                  </label>
                );
              })}
            </div>
          </fieldset>
        )}
      </Modal.Body>
      <Modal.Footer className="customizer-footer">
        <div className="customizer-quantity" role="group" aria-label="Unidades">
          <span className="small text-secondary">Unidades</span>
          <Button
            variant="outline-ink"
            size="sm"
            aria-label="Quitar una unidad"
            disabled={quantity <= 1}
            onClick={() => setQuantity((current) => current - 1)}
          >
            −
          </Button>
          <span data-testid="customizer-quantity">{quantity}</span>
          <Button
            variant="outline-ink"
            size="sm"
            aria-label="Añadir una unidad"
            disabled={quantity >= MAX_QUANTITY}
            onClick={() => setQuantity((current) => current + 1)}
          >
            +
          </Button>
        </div>
        <div className="customizer-total">
          {missing.length > 0 && (
            <span className="small text-danger" role="status">
              Te falta elegir: {missing.map((group) => group.name.toLowerCase()).join(', ')}
            </span>
          )}
          <Button variant="primary" size="lg" onClick={handleAdd} disabled={adding || missing.length > 0}>
            {adding && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
            Añadir al carrito ·{' '}
            <span data-testid="customizer-price">{formatPrice((Math.round(Number(unitPrice) * 100) * quantity) / 100)}</span>
          </Button>
        </div>
      </Modal.Footer>
    </Modal>
  );
}

// "Personalizar" for the product chosen in a group of one product of a kombo, when it can be customized: it loads the
// detail of the product and shows its ingredients, extras and groups. value is { detail, value } or undefined.
function ChoiceCustomization({ group, option, value, onChange }) {
  const [state, setState] = useState({ loading: false, error: false });
  if (!option?.customizable || group.numberOfChoices !== 1) {
    return null;
  }
  if (value && value.detail.id === option.id) {
    return (
      <div className="customizer-choice-customization">
        <IngredientChoices
          detail={value.detail}
          value={value.value}
          onChange={(changed) => onChange({ detail: value.detail, value: changed })}
        />
      </div>
    );
  }

  async function open() {
    setState({ loading: true, error: false });
    try {
      const detail = await getProduct(option.id);
      setState({ loading: false, error: false });
      onChange({ detail, value: defaultCustomization(detail) });
    } catch {
      setState({ loading: false, error: true });
    }
  }

  return (
    <div className="mt-2">
      <Button variant="outline-ink" size="sm" onClick={open} disabled={state.loading}>
        {state.loading && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
        Personalizar {option.name}
      </Button>
      {state.error && <span className="small text-danger ms-2">No hemos podido cargarlo. Inténtalo de nuevo.</span>}
    </div>
  );
}

// An option of a group where several products are chosen: its picture, its name and a counter
function CountOption({ group, option, units, full, onChange }) {
  return (
    <div className={`customizer-option${units > 0 ? ' is-chosen' : ''}`}>
      <ProductPicture product={option} className="customizer-option-picture" />
      <span className="customizer-option-name">{option.name}</span>
      {option.id === group.defaultProduct.id && <span className="customizer-badge">Recomendado</span>}
      <div className="customizer-counter" role="group" aria-label={`Unidades de ${option.name}`}>
        <Button
          variant="outline-ink"
          size="sm"
          aria-label={`Quitar ${option.name}`}
          disabled={units === 0}
          onClick={() => onChange(units - 1)}
        >
          −
        </Button>
        <span>{units}</span>
        <Button variant="outline-ink" size="sm" aria-label={`Añadir ${option.name}`} disabled={full}
          onClick={() => onChange(units + 1)}>
          +
        </Button>
      </div>
    </div>
  );
}

// Picture of a product, or the logo when it has none
function ProductPicture({ product, className }) {
  const [failed, setFailed] = useState(false);
  return (
    <span className={className} aria-hidden="true">
      <img src={failed ? '/logo-icon.png' : productImageUrl(product.id)} alt="" onError={() => setFailed(true)} />
    </span>
  );
}
