import { useEffect, useState } from 'react';

// The value, but only once it has not changed for delayMs milliseconds: the menu search asks the REST API when the
// user stops writing, not with every key
export default function useDebouncedValue(value, delayMs) {
  const [debounced, setDebounced] = useState(value);

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delayMs);
    return () => clearTimeout(timer);
  }, [value, delayMs]);

  return debounced;
}
