import { useState } from 'react';
import { Button, Modal, Spinner } from 'react-bootstrap';
import { ApiError } from '../services/httpClient';
import { deleteIngredient } from '../services/ingredientService';
import { CATEGORY_LABELS } from '../services/productService';

// Confirmation before deleting an ingredient. The server does not delete an ingredient that products or the extras
// of a category use (409): the window then says which ones, so the administrator changes them first.
export default function DeleteIngredientModal({ ingredient, onCancel, onDeleted }) {
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState(null);

  async function handleDelete() {
    setDeleting(true);
    setError(null);
    try {
      await deleteIngredient(ingredient.id);
    } catch (err) {
      setError(deleteErrorMessage(err));
      setDeleting(false);
      return;
    }
    onDeleted(ingredient);
  }

  return (
    <Modal show onHide={onCancel} centered>
      <Modal.Header closeButton>
        <Modal.Title as="h2" className="h4">
          ¿Eliminar {ingredient.name}?
        </Modal.Title>
      </Modal.Header>
      <Modal.Body>
        {error ? (
          <p role="alert" className="text-danger mb-0">{error}</p>
        ) : (
          <p className="mb-0">
            Se quitará del inventario. Los pedidos ya hechos conservan su nombre. No se puede deshacer.
          </p>
        )}
      </Modal.Body>
      <Modal.Footer>
        <Button variant="outline-ink" onClick={onCancel} disabled={deleting}>
          {error ? 'Cerrar' : 'Cancelar'}
        </Button>
        {!error && (
          <Button variant="danger" onClick={handleDelete} disabled={deleting}>
            {deleting && <Spinner animation="border" size="sm" className="me-2" aria-hidden="true" />}
            Sí, eliminar
          </Button>
        )}
      </Modal.Footer>
    </Modal>
  );
}

// 409: the products and the categories (extras) that use the ingredient
function deleteErrorMessage(error) {
  if (error instanceof ApiError && error.status === 409) {
    const products = (error.problem.products ?? []).map((product) => product.name);
    const extras = (error.problem.categories ?? []).map(
      (category) => `extra de ${(CATEGORY_LABELS[category] ?? category).toLowerCase()}`,
    );
    return `No se puede eliminar porque lo usan: ${[...products, ...extras].join(', ')}. Quítalo antes de ellos.`;
  }
  return 'No hemos podido eliminar el ingrediente. Inténtalo de nuevo.';
}
