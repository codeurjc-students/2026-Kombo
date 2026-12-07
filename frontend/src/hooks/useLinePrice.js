import useQuote from './useQuote';

// Price of a line calculated by the server at this moment, for the size selector of the product detail:
// { line, error }. line is null while the first price loads.
export default function useLinePrice(request) {
  const { quote, error } = useQuote([request]);
  return { line: quote?.lines[0] ?? null, error };
}
