import { useEffect, useState } from 'react';
import { quoteLines } from '../services/orderService';

// Prices calculated by the server at this moment for some lines (POST /api/v1/quotes): { quote, error }. quote is
// null while the first prices load; when the lines change, the previous quote is kept until the new one arrives.
export default function useQuote(lines) {
  const [state, setState] = useState({ quote: null, error: null });
  // The lines are compared by their content, so a new array with the same data does not ask again
  const body = JSON.stringify(lines);

  useEffect(() => {
    let active = true;
    quoteLines(JSON.parse(body))
      .then((quote) => active && setState({ quote, error: null }))
      .catch((error) => active && setState((current) => ({ ...current, error })));
    return () => {
      active = false;
    };
  }, [body]);

  return state;
}
