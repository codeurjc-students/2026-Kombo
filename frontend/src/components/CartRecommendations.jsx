import { useEffect, useState } from 'react';
import { useCart } from '../context/CartContext';
import { getRecommendations } from '../services/productService';
import ProductCard from './ProductCard';

// "Te puede interesar" section of the cart: the best-selling products at this hour that are not in the cart, with the
// same cards as the menu. When a product is added it leaves the section and the next one takes its place (they are
// asked for again each time the products of the cart change, not their units). With an empty cart they are the
// best-selling products of the menu. Without recommendations, or if they
// cannot be loaded, the cart works the same without the section.
export default function CartRecommendations() {
  const { items } = useCart();
  const [products, setProducts] = useState([]);
  const cartIds = [...new Set(items.map((item) => item.product.id))];
  // A text with the ids: the effect only runs when the products of the cart are other ones
  const cartKey = cartIds.toSorted((a, b) => a - b).join(',');

  useEffect(() => {
    let active = true;
    getRecommendations(cartKey ? cartKey.split(',') : [])
      .then((page) => {
        if (active) {
          setProducts(page.content);
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [cartKey]);

  // A product just added is hidden at once, without waiting for the new recommendations
  const recommendations = products.filter((product) => !cartIds.includes(product.id));
  if (recommendations.length === 0) {
    return null;
  }

  return (
    <section className="mt-5" aria-labelledby="recommendations-title">
      <h2 id="recommendations-title" className="mb-3">Te puede interesar</h2>
      <div className="product-grid">
        {recommendations.map((product) => (
          <ProductCard key={product.id} product={product} />
        ))}
      </div>
    </section>
  );
}
