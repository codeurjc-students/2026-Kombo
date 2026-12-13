package es.urjc.kombo.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.engine.jdbc.proxy.BlobProxy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Image;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientGroup;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.model.Settings;
import es.urjc.kombo.model.User;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.repository.ProductRepository;
import es.urjc.kombo.repository.UserRepository;

// Loads representative sample data when the application starts and the database is empty.
// It only exists when kombo.sample-data.enabled is true (the default value).
@Component
// Fully qualified because es.urjc.kombo.model.Order is also imported; runs after AdminInitializer
@org.springframework.core.annotation.Order(2)
@ConditionalOnProperty(name = "kombo.sample-data.enabled", havingValue = "true", matchIfMissing = true)
public class SampleDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private static final String IMAGES_FOLDER = "sample-images/";
    private static final String BURGERS = "Burgers";
    private static final String SIDES = "Sides";
    private static final String DRINKS = "Drinks";
    private static final String COMBOS = "Combos";
    // Ingredient names and product keys used more than once
    private static final String UNITS = "unidades";
    private static final String BURGER_BUN = "Pan de hamburguesa";
    private static final String BEEF = "Carne de ternera";
    private static final String CHEDDAR = "Queso cheddar";
    private static final String LETTUCE = "Lechuga";
    private static final String CHICKEN_NUGGETS = "Nuggets de pollo";
    private static final String COLA = "Refresco de cola";
    private static final String ORANGE_SODA = "Refresco de naranja";
    private static final String CLASSIC_BURGER = "classic-burger";
    private static final String CHICKEN_BURGER = "chicken-burger";
    private static final String FRENCH_FRIES = "french-fries";
    private static final String OPEN_COMBO = "open-menu";
    private static final String CHOCOLATE_SYRUP = "Sirope de chocolate";

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryExtraRepository categoryExtraRepository;

    private final Map<String, Ingredient> ingredients = new HashMap<>();
    private final Map<String, Product> products = new HashMap<>();

    public SampleDataLoader(IngredientRepository ingredientRepository, ProductRepository productRepository,
            UserRepository userRepository, OrderRepository orderRepository, PasswordEncoder passwordEncoder,
            CategoryExtraRepository categoryExtraRepository) {
        this.ingredientRepository = ingredientRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryExtraRepository = categoryExtraRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0) {
            log.info("Sample data not loaded: the database already has data");
            return;
        }
        createIngredients();
        createProducts();
        createExtras();
        createCombos();
        User customer = createUsers();
        createOrders(customer);
        log.info("Sample data loaded: {} ingredients, {} products and combos, {} users and {} orders",
                ingredientRepository.count(), productRepository.count(), userRepository.count(),
                orderRepository.count());
    }

    // Names, descriptions and units are in Spanish because the application shows them to the users
    private void createIngredients() {
        // name, unit, stock, alert limit (bacon starts below its limit to show a low stock ingredient)
        saveIngredient(BURGER_BUN, UNITS, 200, 50);
        saveIngredient(BEEF, UNITS, 150, 40);
        saveIngredient("Filete de pollo", UNITS, 100, 30);
        saveIngredient(CHEDDAR, "lonchas", 300, 80);
        saveIngredient("Bacon", "lonchas", 40, 50);
        saveIngredient(LETTUCE, "g", 3000, 1000);
        saveIngredient("Tomate", "g", 4000, 1000);
        saveIngredient("Mayonesa", "g", 2000, 500);
        saveIngredient("Patatas", "g", 20000, 5000);
        saveIngredient(CHICKEN_NUGGETS, UNITS, 400, 100);
        saveIngredient(COLA, UNITS, 120, 30);
        saveIngredient(ORANGE_SODA, UNITS, 80, 20);
        saveIngredient("Botella de agua", UNITS, 100, 30);
        saveIngredient("Helado de vainilla", "g", 5000, 1000);
        saveIngredient(CHOCOLATE_SYRUP, "ml", 2000, 500);
        saveIngredient("Sirope de caramelo", "ml", 2000, 500);
        saveIngredient("Sirope de fresa", "ml", 2000, 500);
    }

    // Each product has a key in English, which is also the name of its picture in sample-images/.
    // The first four products are the ones used by the existing UI and REST API tests.
    private void createProducts() {
        saveProduct(CLASSIC_BURGER, "Hamburguesa clásica", "8.50",
                "Hamburguesa de ternera con lechuga, tomate y queso", BURGERS,
                Map.of(BURGER_BUN, 1, BEEF, 1, CHEDDAR, 1, LETTUCE, 20, "Tomate", 30));
        saveProduct(CHICKEN_BURGER, "Hamburguesa de pollo", "7.90", "Hamburguesa de pollo crujiente con mayonesa",
                BURGERS, Map.of(BURGER_BUN, 1, "Filete de pollo", 1, LETTUCE, 20, "Mayonesa", 15));
        saveProduct(FRENCH_FRIES, "Patatas fritas", "2.95", "Ración mediana de patatas fritas", SIDES,
                Map.of("Patatas", 150));
        saveProduct("cola", COLA, "2.20", "Refresco de cola de 500 ml", DRINKS,
                Map.of(COLA, 1));
        saveProduct("bacon-cheeseburger", "Hamburguesa doble con bacon", "9.90",
                "Doble hamburguesa de ternera con bacon y queso cheddar", BURGERS,
                Map.of(BURGER_BUN, 1, BEEF, 2, CHEDDAR, 2, "Bacon", 2));
        saveProduct("chicken-nuggets", CHICKEN_NUGGETS, "5.50", "Seis nuggets de pollo", SIDES,
                Map.of(CHICKEN_NUGGETS, 6));
        saveProduct("orange-soda", ORANGE_SODA, "2.20", "Refresco de naranja de 500 ml", DRINKS,
                Map.of(ORANGE_SODA, 1));
        saveProduct("water", "Agua", "1.50", "Botella de agua de 500 ml", DRINKS, Map.of("Botella de agua", 1));
        saveProduct("chocolate-sundae", "Sundae de chocolate", "3.50", "Helado de vainilla con sirope de chocolate",
                "Desserts", Map.of("Helado de vainilla", 150));
        // The syrup is chosen: 1 included (chocolate by default) and up to 3, each one more for 0,50 €
        products.get("chocolate-sundae").addIngredientGroup(new IngredientGroup("Sirope", 1, 3,
                new BigDecimal("0.50"), 30, List.of(ingredients.get(CHOCOLATE_SYRUP),
                        ingredients.get("Sirope de caramelo"), ingredients.get("Sirope de fresa")),
                ingredients.get(CHOCOLATE_SYRUP)));
    }

    // Extras that can be added to every burger: ingredient, quantity of each unit, price and most units
    private void createExtras() {
        saveExtra("Burgers", "Bacon", 1, "1.00", 2);
        saveExtra("Burgers", CHEDDAR, 1, "0.80", 3);
        saveExtra("Burgers", BEEF, 1, "2.50", 2);
    }

    // Every kombo is made of slots (choice groups). A slot with a single option works as a fixed product; the
    // drinks are every active drink ("Todas las bebidas").
    private void createCombos() {
        saveCombo("classic-menu", "Kombo clásico", "11.50", "Hamburguesa clásica, acompañamiento y bebida a elegir",
                slot("Hamburguesa", 1, CLASSIC_BURGER), sides(1, FRENCH_FRIES), drinks(1, "cola"));
        saveCombo("chicken-menu", "Kombo de pollo", "10.90",
                "Hamburguesa de pollo, acompañamiento y bebida a elegir",
                slot("Hamburguesa", 1, CHICKEN_BURGER), sides(1, FRENCH_FRIES), drinks(1, "orange-soda"));
        saveCombo("family-menu", "Kombo familiar", "29.90",
                "Dos hamburguesas clásicas, dos de pollo, cuatro acompañamientos y cuatro bebidas a elegir",
                slot("Hamburguesas clásicas", 2, CLASSIC_BURGER), slot("Hamburguesas de pollo", 2, CHICKEN_BURGER),
                sides(4, FRENCH_FRIES), drinks(4, "cola"));
        // The customer chooses the burger (beef by default, or chicken) and any active drink (cola by default)
        saveCombo("classic-menu", OPEN_COMBO, "Kombo a tu gusto", "10.50", "Elige tu hamburguesa y tu bebida",
                slot("Hamburguesa", 1, CLASSIC_BURGER, CHICKEN_BURGER), drinks(1, "cola"));
    }

    // A slot with the products of the keys: the first one is the default product
    private ChoiceGroup slot(String name, int choices, String... keys) {
        List<Product> options = Arrays.stream(keys).map(products::get).toList();
        return new ChoiceGroup(name, choices, false, options, options.get(0));
    }

    // The sides to choose: fries or nuggets, with the default of the key
    private ChoiceGroup sides(int choices, String defaultKey) {
        return new ChoiceGroup("Acompañamiento", choices, false,
                List.of(products.get(FRENCH_FRIES), products.get("chicken-nuggets")), products.get(defaultKey));
    }

    // Every active drink, with the default of the key
    private ChoiceGroup drinks(int choices, String defaultKey) {
        return new ChoiceGroup("Bebida", choices, true, List.of(), products.get(defaultKey));
    }

    // A customer and an employee (the administrator is created by AdminInitializer); returns the customer, who places some of the sample orders
    private User createUsers() {
        User customer = new User("Lucía", "García", "customer@kombo.com", "600111222",
                passwordEncoder.encode("customer"), User.Role.CUSTOMER);
        customer.addAddress("Calle Tulipán s/n, 28933 Móstoles, Madrid");
        userRepository.save(customer);
        userRepository.save(new User("Carlos", "López", "employee@kombo.com", "600333444",
                passwordEncoder.encode("employee"), User.Role.EMPLOYEE));
        return customer;
    }

    // Orders of the customer and of anonymous users, in every status
    private void createOrders(User customer) {
        Order delivered = new Order(customer, Order.DeliveryType.DELIVERY, Order.PaymentMethod.CARD);
        delivered.addLine(products.get("classic-menu"), 1);
        delivered.addLine(products.get("water"), 1);
        delivered.addLine(openComboLine(Product.Size.LARGE, CHICKEN_BURGER, "orange-soda"));
        delivered.setDeliveryAddress(customer.getAddresses().get(0));
        delivered.setDeliveryCost(new BigDecimal("2.50"));
        delivered.setPaid(true);
        delivered.setStatus(Order.OrderStatus.DELIVERED);
        delivered.setDeliveredAt(LocalDateTime.now(ZoneId.systemDefault()));
        saveOrder(delivered);

        Order inPreparation = new Order(customer, Order.DeliveryType.TAKE_AWAY, Order.PaymentMethod.CASH);
        inPreparation.addLine(products.get(CHICKEN_BURGER), 2);
        inPreparation.addLine(products.get(FRENCH_FRIES), 1);
        saveOrder(inPreparation);

        Order ready = new Order(null, Order.DeliveryType.EAT_IN, Order.PaymentMethod.CARD);
        ready.addLine(products.get("family-menu"), 1);
        ready.setCustomerName("Pablo Sánchez");
        ready.setCustomerEmail("pablo@example.com");
        ready.setCustomerPhone("600777888");
        ready.setPaid(true);
        ready.setStatus(Order.OrderStatus.READY);
        saveOrder(ready);

        Order cancelled = new Order(null, Order.DeliveryType.TAKE_AWAY, Order.PaymentMethod.CASH);
        cancelled.addLine(products.get("cola"), 1);
        cancelled.setCustomerName("Marta Ruiz");
        cancelled.setCustomerPhone("600999000");
        cancelled.setStatus(Order.OrderStatus.CANCELLED);
        saveOrder(cancelled);
    }

    // A line of the open kombo with a size and the products chosen in its two slots, priced with the default
    // supplements (the sample data has no settings row yet)
    private OrderLine openComboLine(Product.Size size, String burger, String drink) {
        Combo combo = (Combo) products.get(OPEN_COMBO);
        List<ChoiceGroup> groups = combo.getChoiceGroups();
        return new OrderLine(combo, 1, size, new Settings().supplementFor(size), List.of(
                new OrderLineChoice(groups.get(0), products.get(burger)),
                new OrderLineChoice(groups.get(1), products.get(drink))));
    }

    private void saveIngredient(String name, String unit, int stock, int alertLimit) {
        ingredients.put(name, ingredientRepository.save(new Ingredient(name, unit, stock, alertLimit)));
    }

    private void saveExtra(String category, String ingredient, int quantity, String price, int maxUnits) {
        categoryExtraRepository.save(new CategoryExtra(category, ingredients.get(ingredient), quantity,
                new BigDecimal(price), maxUnits));
    }

    private void saveProduct(String key, String name, String price, String description, String category,
            Map<String, Integer> recipe) {
        Product product = new Product(name, new BigDecimal(price), description, category);
        recipe.forEach((ingredient, quantity) -> product.addIngredient(ingredients.get(ingredient), quantity));
        product.setImage(loadImage(key, name));
        products.put(key, productRepository.save(product));
    }

    private void saveCombo(String key, String name, String price, String description, ChoiceGroup... slots) {
        saveCombo(key, key, name, price, description, slots);
    }

    // imageKey: the picture in sample-images/; key: the key of the kombo in the products map
    private void saveCombo(String imageKey, String key, String name, String price, String description,
            ChoiceGroup... slots) {
        Combo combo = new Combo(name, new BigDecimal(price), description, COMBOS);
        Arrays.stream(slots).forEach(combo::addChoiceGroup);
        combo.setImage(loadImage(imageKey, name));
        products.put(key, productRepository.save(combo));
    }

    // Same numbering as the orders placed in the application: ORDER_NUMBER_OFFSET + id
    private void saveOrder(Order order) {
        orderRepository.save(order).assignOrderNumber();
    }

    // Reads resources/sample-images/<key>.jpg (or .jpeg or .png). Without the file, the product has no image.
    private Image loadImage(String key, String productName) {
        for (String extension : List.of("jpg", "jpeg", "png")) {
            ClassPathResource resource = new ClassPathResource(IMAGES_FOLDER + key + "." + extension);
            if (resource.exists()) {
                String contentType = extension.equals("png") ? "image/png" : "image/jpeg";
                return new Image(BlobProxy.generateProxy(readBytes(resource)), contentType, productName);
            }
        }
        log.warn("Sample image not found: {}{}.jpg", IMAGES_FOLDER, key);
        return null;
    }

    private static byte[] readBytes(ClassPathResource resource) {
        try (InputStream input = resource.getInputStream()) {
            return input.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Sample image could not be read: " + resource.getPath(), exception);
        }
    }
}
