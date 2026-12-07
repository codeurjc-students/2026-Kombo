import { useCallback } from 'react';
import { useNavigate } from 'react-router';
import useAddToCart from './useAddToCart';

// "Repetir pedido": adds the lines of a past order to the cart, with the same units, size and choices, and opens the
// cart. The server prices them again with the current prices (the order line keeps the price paid then); a product
// that is no longer on the menu is left out and a choice that is no longer valid is replaced by the default one, and
// the cart shows those warnings.
export default function useRepeatOrder() {
  const addToCart = useAddToCart();
  const navigate = useNavigate();

  return useCallback(
    async (order) => {
      try {
        const quote = await addToCart(order.lines);
        await navigate('/cart', {
          state: {
            message: `Hemos añadido al carrito los productos del pedido nº ${order.orderNumber}.`,
            warnings: quote.warnings,
          },
        });
      } catch {
        await navigate('/cart', { state: { warnings: ['No hemos podido repetir el pedido. Inténtalo de nuevo.'] } });
      }
    },
    [addToCart, navigate],
  );
}
