package es.urjc.kombo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import es.urjc.kombo.dto.ChoiceGroupRequestDTO;
import es.urjc.kombo.dto.CustomizationRequestDTO;
import es.urjc.kombo.dto.OrderLineChoiceRequestDTO;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.ProductRepository;

// The slots (choice groups) of the kombos: the only place that knows which products are the options of a slot,
// used by the detail of the kombo, the orders and the quotes. It also checks the slots written by the administrator
// and the products chosen by the customer. It is called inside the transactions of ProductService and
// PricingService (the options of a slot are loaded lazily).
@Service
public class ChoiceGroupService {

    // Category of the drinks: the options of a "Todas las bebidas" slot
    public static final String DRINKS = "Drinks";


    private final ProductRepository productRepository;
    private final CustomizationService customizationService;

    public ChoiceGroupService(ProductRepository productRepository, CustomizationService customizationService) {
        this.productRepository = productRepository;
        this.customizationService = customizationService;
    }

    // The options of a slot at this moment, sorted by name: the active drinks (also the ones created after the
    // kombo) with allDrinks, otherwise the products chosen by the administrator that are still active
    public List<Product> optionsOf(ChoiceGroup group) {
        if (group.isAllDrinks()) {
            return productRepository.findByActiveTrueAndCategoryOrderByName(DRINKS);
        }
        return group.getOptions().stream()
                .filter(Product::isActive)
                .sorted(Comparator.comparing(Product::getName))
                .toList();
    }

    // The slots of a kombo written by the administrator. Each one has at least 1 option (active products that are not
    // kombos, each one once; a single option works as a fixed product) or allDrinks, and its default product is one
    // of its options.
    public List<ChoiceGroup> createGroups(List<ChoiceGroupRequestDTO> requests) {
        List<ChoiceGroup> groups = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            groups.add(createGroup(requests.get(index), "choiceGroups[" + index + "]"));
        }
        return groups;
    }

    private ChoiceGroup createGroup(ChoiceGroupRequestDTO request, String field) {
        Product defaultProduct = findOption(request.defaultProductId(), field + ".defaultProductId");
        List<Product> options = new ArrayList<>();
        if (request.allDrinks()) {
            if (!DRINKS.equals(defaultProduct.getCategory())) {
                throw new InvalidProductException(field + ".defaultProductId: the default product of a slot with "
                        + "every drink must be a drink");
            }
        } else {
            List<Long> ids = request.optionIds() == null ? List.of() : request.optionIds();
            Set<Long> seen = new HashSet<>();
            for (Long id : ids) {
                if (!seen.add(id)) {
                    throw new InvalidProductException(field + ".optionIds: product " + id + " is repeated");
                }
                options.add(findOption(id, field + ".optionIds"));
            }
            if (options.isEmpty()) {
                throw new InvalidProductException(field + ".optionIds: a slot has at least 1 option");
            }
            if (!options.contains(defaultProduct)) {
                throw new InvalidProductException(field + ".defaultProductId: the default product must be one of "
                        + "the options");
            }
        }
        return new ChoiceGroup(request.name().trim(), request.numberOfChoices(), request.allDrinks(), options,
                defaultProduct);
    }

    private Product findOption(Long id, String field) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new InvalidProductException(
                        field + ": product " + id + " does not exist or is not active"));
        if (product instanceof Combo) {
            throw new InvalidProductException(field + ": a combo cannot be an option of another combo");
        }
        return product;
    }

    // The products chosen by the customer for the slots of a kombo. A slot without choices gets its default product
    // (as many times as numberOfChoices). The rest must have exactly numberOfChoices choices, each one an option of
    // the slot at this moment. In the strict mode (orders) a wrong choice is a 400 (InvalidOrderException); in the
    // repair mode (quotes, for example "Repetir pedido") it is replaced by the default and a warning is added.
    public List<OrderLineChoice> resolveChoices(Product product, List<OrderLineChoiceRequestDTO> requested,
            boolean repair, List<String> warnings) {
        List<OrderLineChoiceRequestDTO> sent = requested == null ? List.of() : requested;
        if (!(product instanceof Combo combo) || !combo.isCustomizable()) {
            if (!sent.isEmpty()) {
                reject(repair, "choices: product " + product.getId() + " has no choice groups");
                warnings.add("«" + product.getName() + "» ya no tiene nada que elegir: se ha añadido tal cual.");
            }
            return List.of();
        }
        Set<Long> groupIds = new HashSet<>();
        combo.getChoiceGroups().forEach(group -> groupIds.add(group.getId()));
        if (sent.stream().anyMatch(choice -> !groupIds.contains(choice.groupId()))) {
            reject(repair, "choices: a group is not a slot of product " + product.getId());
            warnings.add("Algunas elecciones de «" + product.getName() + "» ya no existen: se han puesto las "
                    + "predeterminadas.");
        }
        List<OrderLineChoice> choices = new ArrayList<>();
        for (ChoiceGroup group : combo.getChoiceGroups()) {
            choices.addAll(resolveGroup(combo, group, sent, repair, warnings));
        }
        return choices;
    }

    private List<OrderLineChoice> resolveGroup(Combo combo, ChoiceGroup group, List<OrderLineChoiceRequestDTO> sent,
            boolean repair, List<String> warnings) {
        List<OrderLineChoiceRequestDTO> chosen = sent.stream()
                .filter(choice -> group.getId().equals(choice.groupId()))
                .toList();
        if (chosen.isEmpty()) {
            return defaults(group, repair, warnings);
        }
        if (chosen.size() != group.getNumberOfChoices()) {
            reject(repair, "choices: slot '" + group.getName() + "' of product " + combo.getId() + " needs exactly "
                    + group.getNumberOfChoices() + " choices");
            warnings.add("En «" + combo.getName() + "» se ha puesto la opción predeterminada de «" + group.getName()
                    + "».");
            return defaults(group, repair, warnings);
        }
        List<Product> options = optionsOf(group);
        List<OrderLineChoice> choices = new ArrayList<>();
        for (OrderLineChoiceRequestDTO choice : chosen) {
            Long id = choice.productId();
            Optional<Product> option = options.stream().filter(product -> product.getId().equals(id)).findFirst();
            if (option.isEmpty()) {
                reject(repair, "choices: product " + id + " is not an option of slot '" + group.getName() + "'");
                warnings.add("Una elección de «" + group.getName() + "» en «" + combo.getName() + "» ya no está "
                        + "disponible: se ha cambiado por «" + group.getDefaultProduct().getName() + "».");
            }
            // The chosen product with its changes; a replaced one gets no changes
            choices.add(choiceOf(group, option.orElse(group.getDefaultProduct()),
                    option.isPresent() ? choice.customization() : null, repair, warnings));
        }
        choices.sort(Comparator.comparing(OrderLineChoice::getProductName));
        return choices;
    }

    private List<OrderLineChoice> defaults(ChoiceGroup group, boolean repair, List<String> warnings) {
        List<OrderLineChoice> choices = new ArrayList<>();
        for (int i = 0; i < group.getNumberOfChoices(); i++) {
            choices.add(choiceOf(group, group.getDefaultProduct(), null, repair, warnings));
        }
        return choices;
    }

    // A product chosen in a slot with the changes of the customer (CustomizationService)
    private OrderLineChoice choiceOf(ChoiceGroup group, Product product, CustomizationRequestDTO customization,
            boolean repair, List<String> warnings) {
        CustomizationService.Customization changes = customizationService.resolve(product, customization, repair,
                warnings);
        return new OrderLineChoice(group, product, changes.changes(), changes.supplement());
    }

    private static void reject(boolean repair, String message) {
        if (!repair) {
            throw new InvalidOrderException(message);
        }
    }
}
