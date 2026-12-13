package es.urjc.kombo.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.dto.OrderLineDTO;
import es.urjc.kombo.dto.OrderLineMapper;
import es.urjc.kombo.dto.OrderLineRequestDTO;
import es.urjc.kombo.dto.QuoteDTO;
import es.urjc.kombo.dto.QuoteRequestDTO;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.model.Settings;
import es.urjc.kombo.repository.ProductRepository;

// The only place where the price of a line is calculated: the current price of the product plus the supplement of
// its size (once for each unit, also for a kombo, never for each product it includes) plus the supplement of the
// changes of the customer (CustomizationService), also the ones of the products of a kombo. The price sent by the
// client, if any, is ignored. Used by the checkout (OrderService, strict mode) and by the quotes of the cart, the
// customization screen and "Repetir pedido" (repair mode).
@Service
public class PricingService {

    private final ProductRepository productRepository;
    private final ChoiceGroupService choiceGroupService;
    private final SettingsService settingsService;
    private final OrderLineMapper orderLineMapper;
    private final CustomizationService customizationService;

    public PricingService(ProductRepository productRepository, ChoiceGroupService choiceGroupService,
            SettingsService settingsService, OrderLineMapper orderLineMapper,
            CustomizationService customizationService) {
        this.productRepository = productRepository;
        this.choiceGroupService = choiceGroupService;
        this.settingsService = settingsService;
        this.orderLineMapper = orderLineMapper;
        this.customizationService = customizationService;
    }

    // Prices the lines of a cart or of a past order with the current prices. It never fails because of the menu:
    // a product that is no longer on the menu is left out and a choice that is no longer valid is replaced by the
    // default one, with a warning for the customer. Not read-only: the settings row may be created the first time.
    @Transactional
    public QuoteDTO quote(QuoteRequestDTO request) {
        Settings settings = settingsService.findSettings();
        List<String> warnings = new ArrayList<>();
        List<OrderLineDTO> lines = new ArrayList<>();
        for (OrderLineRequestDTO requested : request.lines()) {
            OrderLine line = priceLine(requested, settings, true, warnings);
            if (line != null) {
                lines.add(orderLineMapper.toDTO(line));
            }
        }
        BigDecimal subtotal = lines.stream().map(OrderLineDTO::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new QuoteDTO(lines, subtotal, warnings);
    }

    // A priced line (not saved). Strict mode (repair false): a product that is not on the menu, a size that the
    // product does not have or a wrong choice is a 400. Repair mode: they are left out or replaced, with a warning,
    // and null is returned for a product that is not on the menu.
    public OrderLine priceLine(OrderLineRequestDTO request, Settings settings, boolean repair, List<String> warnings) {
        Optional<Product> found = productRepository.findByIdAndActiveTrue(request.productId());
        if (found.isEmpty()) {
            if (!repair) {
                throw new InvalidOrderException("Product " + request.productId() + " is not on the menu");
            }
            String name = productRepository.findById(request.productId()).map(Product::getName).orElse("Un producto");
            warnings.add("«" + name + "» ya no está en la carta: no se ha añadido.");
            return null;
        }
        Product product = found.get();
        Product.Size size = sizeFor(product, request.size(), repair);
        CustomizationService.Customization customization = customizationService.resolve(product,
                request.customization(), repair, warnings);
        return new OrderLine(product, request.quantity(), size, supplementFor(size, settings),
                choiceGroupService.resolveChoices(product, request.choices(), repair, warnings),
                customization.changes(), customization.supplement());
    }

    // A product with sizes that comes without a size is small (the carts and orders from before the sizes). A
    // product without sizes has no size; asking for one is a 400 in the strict mode and is ignored when repairing.
    public static Product.Size sizeFor(Product product, Product.Size requested, boolean repair) {
        if (!product.hasSizes()) {
            if (requested != null && !repair) {
                throw new InvalidOrderException("size: product " + product.getId() + " has no sizes");
            }
            return null;
        }
        return requested == null ? Product.Size.SMALL : requested;
    }

    // Supplement of a size (null for the products without sizes): the same amount for a single product and for a
    // whole kombo
    public static BigDecimal supplementFor(Product.Size size, Settings settings) {
        return size == null ? null : settings.supplementFor(size);
    }
}
