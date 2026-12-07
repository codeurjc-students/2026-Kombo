import { useCallback } from 'react';
import { useCart } from '../context/CartContext';
import { quoteLines } from '../services/orderService';

// Adds lines to the cart priced by the server: request is { productId, quantity, size, choices } (or a list of
// them). Returns the quote, whose warnings explain what could not be added as it was.
export default function useAddToCart() {
  const { addItem } = useCart();

  return useCallback(
    async (request) => {
      const quote = await quoteLines(Array.isArray(request) ? request : [request]);
      quote.lines.forEach((line) => addItem(line));
      return quote;
    },
    [addItem],
  );
}
