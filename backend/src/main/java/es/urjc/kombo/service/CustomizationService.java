package es.urjc.kombo.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.dto.AddedIngredientRequestDTO;
import es.urjc.kombo.dto.CustomizationRequestDTO;
import es.urjc.kombo.dto.ExtraDTO;
import es.urjc.kombo.dto.ExtraRequestDTO;
import es.urjc.kombo.dto.IngredientGroupRequestDTO;
import es.urjc.kombo.dto.ProductMapper;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.IngredientGroup;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;

// Customization of the products: the extras of each category (bacon for the burgers...) and the groups of
// ingredients of a product (the syrup of an ice cream). The administrator sets both; the customer uses them.
@Service
public class CustomizationService {

    // The changes of a product in a line and what they add to its unit price
    public record Customization(List<IngredientChange> changes, BigDecimal supplement) {
    }

    private static final Customization NONE = new Customization(List.of(), BigDecimal.ZERO);

    private final CategoryExtraRepository categoryExtraRepository;
    private final IngredientRepository ingredientRepository;
    private final ProductMapper productMapper;

    public CustomizationService(CategoryExtraRepository categoryExtraRepository,
            IngredientRepository ingredientRepository, ProductMapper productMapper) {
        this.categoryExtraRepository = categoryExtraRepository;
        this.ingredientRepository = ingredientRepository;
        this.productMapper = productMapper;
    }

    // The extras that the customer can add to a product: the ones of its category (none for a category that is not
    // customizable, for example the kombos)
    @Transactional(readOnly = true)
    public List<ExtraDTO> extrasOf(Product product) {
        if (!Product.CUSTOMIZABLE_CATEGORIES.contains(product.getCategory())) {
            return List.of();
        }
        return productMapper.toExtraDTOs(
                categoryExtraRepository.findByCategoryOrderByIngredientName(product.getCategory()));
    }

    // The extras of a category for the administrator, one page at a time
    @Transactional(readOnly = true)
    public Page<ExtraDTO> findExtras(String category, Pageable pageable) {
        checkCustomizable(category);
        return categoryExtraRepository.findByCategory(category, pageable).map(productMapper::toExtraDTO);
    }

    // The administrator replaces every extra of a category. Each ingredient once, and it must exist.
    @Transactional
    public List<ExtraDTO> replaceExtras(String category, List<ExtraRequestDTO> requests) {
        checkCustomizable(category);
        List<CategoryExtra> extras = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (int index = 0; index < requests.size(); index++) {
            ExtraRequestDTO request = requests.get(index);
            String field = "extras[" + index + "].ingredientId";
            if (!seen.add(request.ingredientId())) {
                throw new InvalidProductException(field + ": ingredient " + request.ingredientId() + " is repeated");
            }
            extras.add(new CategoryExtra(category, findIngredient(request.ingredientId(), field),
                    request.quantity(), request.price(), request.maxUnits()));
        }
        categoryExtraRepository.deleteByCategory(category);
        categoryExtraRepository.flush();
        return productMapper.toExtraDTOs(categoryExtraRepository.saveAll(extras));
    }

    // The groups of ingredients of a product written by the administrator: options that exist, each one once, the
    // default ingredient among them, and at least as many units in total as the included ones
    public List<IngredientGroup> createGroups(List<IngredientGroupRequestDTO> requests) {
        List<IngredientGroup> groups = new ArrayList<>();
        if (requests == null) {
            return groups;
        }
        for (int index = 0; index < requests.size(); index++) {
            groups.add(createGroup(requests.get(index), "ingredientGroups[" + index + "]"));
        }
        return groups;
    }

    private IngredientGroup createGroup(IngredientGroupRequestDTO request, String field) {
        if (request.maxUnits() < request.includedUnits()) {
            throw new InvalidProductException(field + ".maxUnits: must be at least the included units");
        }
        List<Ingredient> options = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long id : request.optionIds()) {
            if (!seen.add(id)) {
                throw new InvalidProductException(field + ".optionIds: ingredient " + id + " is repeated");
            }
            options.add(findIngredient(id, field + ".optionIds"));
        }
        if (!seen.contains(request.defaultIngredientId())) {
            throw new InvalidProductException(field + ".defaultIngredientId: must be one of the options");
        }
        Ingredient defaultIngredient = options.stream()
                .filter(option -> option.getId().equals(request.defaultIngredientId()))
                .findFirst().orElseThrow();
        return new IngredientGroup(request.name().trim(), request.includedUnits(), request.maxUnits(),
                request.extraPrice(), request.quantity(), options, defaultIngredient);
    }

    // The changes asked by the customer for a product, checked against what the product allows at this moment:
    // ingredients of the product removed (only in the customizable categories), extras of its category (up to their
    // most units) and ingredients chosen in its groups (options of the group, up to its most units in total). Without
    // a request, each group gets its included units of the default ingredient. In the strict mode (orders) a wrong
    // change is a 400; in the repair mode (quotes) it is left out (a group gets its default) with a warning.
    public Customization resolve(Product product, CustomizationRequestDTO request, boolean repair,
            List<String> warnings) {
        if (!product.isCustomizable() || product.getCategory().equals(ProductService.COMBOS)) {
            if (request != null && !isEmpty(request)) {
                reject(repair, "customization: product " + product.getId() + " cannot be customized");
                warnings.add("«" + product.getName() + "» ya no se puede personalizar: se ha añadido tal cual.");
            }
            return NONE;
        }
        List<IngredientChange> changes = new ArrayList<>();
        BigDecimal supplement = BigDecimal.ZERO;
        if (request != null) {
            changes.addAll(removed(product, request, repair, warnings));
            List<AddedIngredientRequestDTO> added = request.added() == null ? List.of() : request.added();
            for (AddedIngredientRequestDTO extra : added.stream().filter(item -> item.groupId() == null).toList()) {
                Optional<CategoryExtra> found = extraOf(product, extra, repair, warnings, changes);
                if (found.isPresent()) {
                    changes.add(IngredientChange.extra(found.get().getIngredient(), extra.units()));
                    supplement = supplement.add(found.get().getPrice().multiply(BigDecimal.valueOf(extra.units())));
                }
            }
            if (added.stream().anyMatch(item -> item.groupId() != null && product.getIngredientGroups().stream()
                    .noneMatch(group -> group.getId().equals(item.groupId())))) {
                reject(repair, "customization: a group is not a group of product " + product.getId());
                warnings.add("Algunas elecciones de «" + product.getName() + "» ya no existen.");
            }
        }
        for (IngredientGroup group : product.getIngredientGroups()) {
            List<IngredientChange> chosen = chosenIn(product, group, request, repair, warnings);
            changes.addAll(chosen);
            int units = chosen.stream().mapToInt(IngredientChange::getUnits).sum();
            supplement = supplement.add(group.supplementFor(units));
        }
        return new Customization(changes, supplement);
    }

    private static List<IngredientChange> removed(Product product, CustomizationRequestDTO request, boolean repair,
            List<String> warnings) {
        List<IngredientChange> changes = new ArrayList<>();
        Set<Long> ids = new LinkedHashSet<>(request.removedIngredientIds() == null ? List.of()
                : request.removedIngredientIds());
        for (Long id : ids) {
            Optional<Ingredient> ingredient = product.hasRemovableIngredients()
                    ? product.getIngredientUsage().keySet().stream().filter(item -> item.getId().equals(id))
                            .findFirst()
                    : Optional.empty();
            if (ingredient.isPresent()) {
                changes.add(IngredientChange.removed(ingredient.get()));
            } else {
                reject(repair, "customization.removedIngredientIds: ingredient " + id + " cannot be removed from "
                        + "product " + product.getId());
                warnings.add("Un ingrediente quitado de «" + product.getName() + "» ya no está en el producto.");
            }
        }
        return changes;
    }

    // The extra of the category of the product for an added ingredient, if it is one and its units are allowed
    private Optional<CategoryExtra> extraOf(Product product, AddedIngredientRequestDTO extra, boolean repair,
            List<String> warnings, List<IngredientChange> changes) {
        boolean repeated = changes.stream().anyMatch(change -> change.getKind() == IngredientChange.Kind.EXTRA
                && change.getIngredient().getId().equals(extra.ingredientId()));
        Optional<CategoryExtra> found = repeated ? Optional.empty()
                : categoryExtraRepository.findByCategoryOrderByIngredientName(product.getCategory()).stream()
                        .filter(item -> item.getIngredient().getId().equals(extra.ingredientId())
                                && extra.units() <= item.getMaxUnits())
                        .findFirst();
        if (found.isEmpty()) {
            reject(repair, "customization.added: ingredient " + extra.ingredientId() + " is not an extra of product "
                    + product.getId() + " (or it is repeated or has too many units)");
            warnings.add("Un extra de «" + product.getName() + "» ya no está disponible: no se ha añadido.");
        }
        return found;
    }

    // The ingredients chosen in a group: the default ones without a request, or the ones sent for the group (none
    // when none is sent). Wrong ones are a 400, or the default ones when repairing.
    private static List<IngredientChange> chosenIn(Product product, IngredientGroup group,
            CustomizationRequestDTO request, boolean repair, List<String> warnings) {
        List<IngredientChange> defaults = group.getIncludedUnits() == 0 ? List.of()
                : List.of(IngredientChange.chosen(group, group.getDefaultIngredient(), group.getIncludedUnits()));
        if (request == null) {
            return defaults;
        }
        List<AddedIngredientRequestDTO> sent = request.added() == null ? List.of() : request.added().stream()
                .filter(item -> group.getId().equals(item.groupId())).toList();
        List<IngredientChange> chosen = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        int units = 0;
        for (AddedIngredientRequestDTO item : sent) {
            Optional<Ingredient> option = group.getOptions().stream()
                    .filter(ingredient -> ingredient.getId().equals(item.ingredientId())).findFirst();
            if (option.isEmpty() || !seen.add(item.ingredientId())) {
                reject(repair, "customization.added: ingredient " + item.ingredientId() + " is not an option of "
                        + "group '" + group.getName() + "' (or it is repeated)");
                warnings.add("En «" + product.getName() + "» se ha puesto la opción predeterminada de «"
                        + group.getName() + "».");
                return defaults;
            }
            chosen.add(IngredientChange.chosen(group, option.get(), item.units()));
            units += item.units();
        }
        if (units > group.getMaxUnits()) {
            reject(repair, "customization.added: group '" + group.getName() + "' has at most " + group.getMaxUnits()
                    + " units");
            warnings.add("En «" + product.getName() + "» se ha puesto la opción predeterminada de «"
                    + group.getName() + "».");
            return defaults;
        }
        return chosen;
    }

    private static boolean isEmpty(CustomizationRequestDTO request) {
        return (request.removedIngredientIds() == null || request.removedIngredientIds().isEmpty())
                && (request.added() == null || request.added().isEmpty());
    }

    private static void reject(boolean repair, String message) {
        if (!repair) {
            throw new InvalidOrderException(message);
        }
    }

    private Ingredient findIngredient(Long id, String field) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new InvalidProductException(field + ": ingredient " + id + " does not exist"));
    }

    private static void checkCustomizable(String category) {
        if (!Product.CUSTOMIZABLE_CATEGORIES.contains(category)) {
            throw new InvalidProductException("category: " + category + " has no extras (only "
                    + String.join(", ", Product.CUSTOMIZABLE_CATEGORIES.stream().sorted().toList()) + ")");
        }
    }
}