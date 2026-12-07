import { useEffect, useState } from 'react';
import { useCart } from '../context/CartContext';
import { quoteLines } from '../services/orderService';

// Prices the whole cart again with the server when the page opens: the current prices and supplements, a cart saved
// before the sizes gets them, and the lines that are no longer on the menu leave the cart. Returns the warnings of
// the server. If the server cannot be reached, the cart keeps its prices (the order is priced again anyway).
export default function useCartPrices() {
  const { items, replaceItems } = useCart();
  const [warnings, setWarnings] = useState([]);
  // Only the cart that was there when the page opened
  const [initialItems] = useState(items);

  useEffect(() => {
    if (initialItems.length === 0) {
      return undefined;
    }
    let active = true;
    quoteLines(initialItems)
      .then((quote) => {
        if (active) {
          replaceItems(quote.lines);
          setWarnings(quote.warnings);
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [initialItems, replaceItems]);

  return warnings;
}
