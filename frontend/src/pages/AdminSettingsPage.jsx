import { useEffect, useState } from 'react';
import { Alert, Button, Form, InputGroup, Spinner } from 'react-bootstrap';
import CategoryExtrasForm from '../components/CategoryExtrasForm';
import ErrorState from '../components/ErrorState';
import LoadingState from '../components/LoadingState';
import useSettings from '../hooks/useSettings';
import { CUSTOMIZABLE_CATEGORIES, getIngredients } from '../services/productService';
import { updateSettings } from '../services/settingsService';
import { formatPrice } from '../utils/format';

// Administrator: change the delivery cost of home deliveries, the percentage of the total that the restaurant
// keeps when a customer cancels a paid order that is already ready, and the supplements of the medium and large
// sizes (the same for every kombo, drink and side; a kombo pays it once). Below, the extras of each customizable
// category.
export default function AdminSettingsPage() {
  const { settings, error } = useSettings();

  if (error) {
    return <ErrorState message="No hemos podido cargar los ajustes." />;
  }
  if (!settings) {
    return <LoadingState />;
  }
  return (
    <>
      <SettingsForm settings={settings} />
      <ExtrasSection />
    </>
  );
}

// The extras of each customizable category (the burgers), each one with its own form
function ExtrasSection() {
  const [state, setState] = useState({ ingredients: null, error: null });

  useEffect(() => {
    let cancelled = false;
    getIngredients()
      .then((ingredients) => !cancelled && setState({ ingredients, error: null }))
      .catch((error) => !cancelled && setState({ ingredients: null, error }));
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <section className="panel settings-panel mt-4" aria-labelledby="extras-title">
      <h2 id="extras-title" className="page-title h3">Extras</h2>
      {state.error && <ErrorState message="No hemos podido cargar los ingredientes." />}
      {!state.error && !state.ingredients && <LoadingState label="Cargando los ingredientes…" />}
      {state.ingredients &&
        CUSTOMIZABLE_CATEGORIES.map((category) => (
          <CategoryExtrasForm key={category.value} category={category} ingredients={state.ingredients} />
        ))}
    </section>
  );
}

// The form starts with the stored values
function SettingsForm({ settings }) {
  const [deliveryCost, setDeliveryCost] = useState(Number(settings.deliveryCost).toFixed(2));
  const [feePercent, setFeePercent] = useState(String(settings.cancellationFeePercent));
  const [mediumSupplement, setMediumSupplement] = useState(Number(settings.mediumSupplement ?? 0).toFixed(2));
  const [largeSupplement, setLargeSupplement] = useState(Number(settings.largeSupplement ?? 0).toFixed(2));
  const [saving, setSaving] = useState(false);
  const [result, setResult] = useState(null);

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    setResult(null);
    try {
      const saved = await updateSettings({
        deliveryCost: Number(deliveryCost),
        cancellationFeePercent: Number(feePercent),
        mediumSupplement: Number(mediumSupplement),
        largeSupplement: Number(largeSupplement),
      });
      setDeliveryCost(Number(saved.deliveryCost).toFixed(2));
      setFeePercent(String(saved.cancellationFeePercent));
      setMediumSupplement(Number(saved.mediumSupplement).toFixed(2));
      setLargeSupplement(Number(saved.largeSupplement).toFixed(2));
      setResult({
        variant: 'success',
        text:
          `Ajustes guardados: envío de ${formatPrice(saved.deliveryCost)} y gasto de cancelación del ` +
          `${saved.cancellationFeePercent} %; suplementos de ${formatPrice(saved.mediumSupplement)} (mediano) y ` +
          `${formatPrice(saved.largeSupplement)} (grande).`,
      });
    } catch {
      setResult({ variant: 'danger', text: 'No hemos podido guardar los ajustes.' });
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="panel settings-panel" aria-labelledby="settings-title">
      <h1 id="settings-title" className="page-title">Ajustes</h1>
      {result && <Alert variant={result.variant}>{result.text}</Alert>}
      <Form onSubmit={handleSubmit}>
        <Form.Group className="mb-3" controlId="settings-delivery-cost">
          <Form.Label>Gastos de envío a domicilio</Form.Label>
          <InputGroup>
            <Form.Control
              type="number"
              required
              min="0"
              max="99.99"
              step="0.01"
              aria-describedby="settings-delivery-cost-help"
              value={deliveryCost}
              onChange={(event) => setDeliveryCost(event.target.value)}
            />
            <InputGroup.Text>€</InputGroup.Text>
          </InputGroup>
          <Form.Text id="settings-delivery-cost-help">
            Los pedidos a domicilio de {formatPrice(settings.freeDeliveryThreshold)} o más no pagan envío.
          </Form.Text>
        </Form.Group>
        <Form.Group className="mb-3" controlId="settings-cancellation-fee">
          <Form.Label>Gasto de cancelación de un pedido listo</Form.Label>
          <InputGroup>
            <Form.Control
              type="number"
              required
              min="0"
              max="100"
              step="1"
              aria-describedby="settings-cancellation-fee-help"
              value={feePercent}
              onChange={(event) => setFeePercent(event.target.value)}
            />
            <InputGroup.Text>%</InputGroup.Text>
          </InputGroup>
          <Form.Text id="settings-cancellation-fee-help">
            Parte del total que se queda el restaurante si el cliente cancela un pedido pagado que ya está listo.
          </Form.Text>
        </Form.Group>
        <fieldset className="mb-3">
          <legend className="form-label fs-6 mb-1">Suplementos por tamaño</legend>
          <p className="small text-secondary mb-2" id="settings-supplements-help">
            Se suman al precio de los kombos, bebidas y acompañamientos. El tamaño pequeño no paga suplemento y un
            kombo lo paga una sola vez.
          </p>
          {[
            ['medium', 'Mediano', mediumSupplement, setMediumSupplement],
            ['large', 'Grande', largeSupplement, setLargeSupplement],
          ].map(([id, label, value, setValue]) => (
            <Form.Group key={id} className="mb-2" controlId={`settings-${id}-supplement`}>
              <Form.Label>Suplemento {label.toLowerCase()}</Form.Label>
              <InputGroup>
                <Form.Control
                  type="number"
                  required
                  min="0"
                  max="9.99"
                  step="0.01"
                  aria-describedby="settings-supplements-help"
                  value={value}
                  onChange={(event) => setValue(event.target.value)}
                />
                <InputGroup.Text>€</InputGroup.Text>
              </InputGroup>
            </Form.Group>
          ))}
        </fieldset>
        <Button type="submit" variant="primary" disabled={saving}>
          {saving && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
          Guardar
        </Button>
      </Form>
    </section>
  );
}
