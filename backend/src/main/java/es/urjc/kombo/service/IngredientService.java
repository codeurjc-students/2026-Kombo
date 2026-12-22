package es.urjc.kombo.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.dto.IngredientMapper;
import es.urjc.kombo.dto.IngredientRequestDTO;
import es.urjc.kombo.dto.ProductReferenceDTO;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.IngredientGroup;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.ComboRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.ProductRepository;

// Inventory of the restaurant: the ingredients, their stock and their alert limit. The administrator creates,
// changes and deletes them; every order uses the ingredients of its products. When an ingredient runs out, the
// products that use it (and the kombos with them as default product) leave the menu until there is stock again.
@Service
@Transactional(readOnly = true)
public class IngredientService {

    private static final Logger LOG = LoggerFactory.getLogger(IngredientService.class);

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;
    private final ComboRepository comboRepository;
    private final CategoryExtraRepository categoryExtraRepository;
    private final IngredientMapper ingredientMapper;

    public IngredientService(IngredientRepository ingredientRepository, ProductRepository productRepository,
            ComboRepository comboRepository, CategoryExtraRepository categoryExtraRepository,
            IngredientMapper ingredientMapper) {
        this.ingredientRepository = ingredientRepository;
        this.productRepository = productRepository;
        this.comboRepository = comboRepository;
        this.categoryExtraRepository = categoryExtraRepository;
        this.ingredientMapper = ingredientMapper;
    }

    public Page<IngredientDTO> findAll(Pageable pageable) {
        return ingredientRepository.findAll(pageable).map(ingredientMapper::toDTO);
    }

    // Inventory of the employees: the ones that ran out first, then the low ones (or only those with lowOnly). The
    // order is fixed by the database, so the Pageable only gives the page and its size.
    public Page<IngredientDTO> findInventory(boolean lowOnly, int page, int size) {
        return ingredientRepository.findInventory(lowOnly, PageRequest.of(page, size)).map(ingredientMapper::toDTO);
    }

    public IngredientDTO findById(long id) {
        return ingredientMapper.toDTO(findIngredient(id));
    }

    @Transactional
    public IngredientDTO create(IngredientRequestDTO request) {
        Ingredient ingredient = new Ingredient(request.name().trim(), request.unit().trim(), request.stock(),
                request.alertLimit(), request.unitCost());
        return ingredientMapper.toDTO(ingredientRepository.save(ingredient));
    }

    // Changes every field; the new stock may take products out of the menu or bring them back
    @Transactional
    public IngredientDTO update(long id, IngredientRequestDTO request) {
        Ingredient ingredient = findIngredient(id);
        ingredient.setName(request.name().trim());
        ingredient.setUnit(request.unit().trim());
        ingredient.setStock(request.stock());
        ingredient.setAlertLimit(request.alertLimit());
        ingredient.setUnitCost(request.unitCost());
        refreshAvailability();
        return ingredientMapper.toDTO(ingredient);
    }

    // The stock left, written by the administrator in the list of the inventory
    @Transactional
    public IngredientDTO updateStock(long id, int stock) {
        Ingredient ingredient = findIngredient(id);
        ingredient.setStock(stock);
        refreshAvailability();
        return ingredientMapper.toDTO(ingredient);
    }

    // An ingredient used by products (recipe or groups of ingredients) or by the extras of a category cannot be
    // deleted (409 with them). The past orders keep its name.
    @Transactional
    public void delete(long id) {
        Ingredient ingredient = findIngredient(id);
        List<ProductReferenceDTO> products = productRepository.findUsingIngredient(ingredient).stream()
                .map(product -> new ProductReferenceDTO(product.getId(), product.getName()))
                .toList();
        List<String> categories = categoryExtraRepository.findCategoriesWithIngredient(ingredient);
        if (!products.isEmpty() || !categories.isEmpty()) {
            throw new IngredientInUseException(products, categories);
        }
        ingredientRepository.detachFromOrders(ingredient);
        ingredientRepository.delete(ingredient);
    }

    // An order takes from the stock what its lines use (409 if there is not enough of some ingredient: nothing is
    // taken). A cancelled order never gives it back.
    @Transactional
    public void consume(List<OrderLine> lines) {
        Map<Ingredient, Integer> usage = usageOf(lines);
        List<Ingredient> missing = usage.entrySet().stream()
                .filter(entry -> !entry.getKey().hasStockFor(entry.getValue()))
                .map(Map.Entry::getKey)
                .sorted(Comparator.comparing(Ingredient::getName))
                .toList();
        if (!missing.isEmpty()) {
            throw new OutOfStockException("Not enough stock for the order", missing);
        }
        usage.forEach(Ingredient::consume);
        refreshAvailability();
    }

    // What the lines use of each ingredient: for each unit, the recipe of the product (or of each product chosen in
    // a kombo) without the ingredients removed by the customer, plus the extras added (quantity of the extra of the
    // category for each unit) and the ingredients chosen in its groups (quantity of the group for each unit)
    public Map<Ingredient, Integer> usageOf(List<OrderLine> lines) {
        Map<Ingredient, Integer> usage = new HashMap<>();
        for (OrderLine line : lines) {
            unitUsageOf(line).forEach(
                    (ingredient, amount) -> usage.merge(ingredient, amount * line.getQuantity(), Integer::sum));
        }
        return usage;
    }

    // Cost of the ingredients of one unit of the line, with the current costs of the inventory
    public BigDecimal unitCostOf(OrderLine line) {
        return unitUsageOf(line).entrySet().stream()
                .map(entry -> entry.getKey().getUnitCost().multiply(BigDecimal.valueOf(entry.getValue())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<Ingredient, Integer> unitUsageOf(OrderLine line) {
        Map<Ingredient, Integer> usage = new HashMap<>();
        if (line.getChoices().isEmpty()) {
            addProductUsage(usage, line.getProduct(), line.getChanges());
        } else {
            line.getChoices().forEach(choice -> addProductUsage(usage, choice.getProduct(), choice.getChanges()));
        }
        return usage;
    }

    private void addProductUsage(Map<Ingredient, Integer> usage, Product product, List<IngredientChange> changes) {
        Set<Ingredient> removed = changes.stream()
                .filter(change -> change.getKind() == IngredientChange.Kind.REMOVED)
                .map(IngredientChange::getIngredient)
                .collect(Collectors.toSet());
        product.getIngredientUsage().forEach((ingredient, amount) -> {
            if (!removed.contains(ingredient)) {
                usage.merge(ingredient, amount, Integer::sum);
            }
        });
        boolean withExtras = changes.stream().anyMatch(change -> change.getKind() == IngredientChange.Kind.EXTRA);
        List<CategoryExtra> extras = withExtras
                ? categoryExtraRepository.findByCategoryOrderByIngredientName(product.getCategory())
                : List.of();
        for (IngredientChange change : changes) {
            int perUnit = switch (change.getKind()) {
                case REMOVED -> 0;
                case EXTRA -> extras.stream().filter(extra -> extra.getIngredient().equals(change.getIngredient()))
                        .mapToInt(CategoryExtra::getQuantity).findFirst().orElse(0);
                case CHOSEN -> product.getIngredientGroups().stream()
                        .filter(group -> group.getId().equals(change.getGroupId()))
                        .mapToInt(IngredientGroup::getQuantity).findFirst().orElse(0);
            };
            if (perUnit > 0) {
                usage.merge(change.getIngredient(), perUnit * change.getUnits(), Integer::sum);
            }
        }
    }

    // Products without stock for one unit leave the menu, and the ones that left because of the stock come back
    // when there is enough again. Then the same for the kombos, which depend on the default products of their slots.
    // A product or kombo deactivated by hand by the administrator is never activated here.
    @Transactional
    public void refreshAvailability() {
        productRepository.findActiveWithoutStock().forEach(product -> {
            product.deactivateForStock();
            LOG.info("Product {} deactivated: an ingredient ran out", product.getId());
        });
        productRepository.findOutOfStockWithStock().forEach(product -> {
            product.reactivateWithStock();
            LOG.info("Product {} activated again: there is stock of its ingredients", product.getId());
        });
        comboRepository.findActiveWithInactiveDefault().forEach(combo -> {
            combo.deactivateForStock();
            LOG.info("Combo {} deactivated: a default product ran out", combo.getId());
        });
        comboRepository.findOutOfStockWithActiveDefaults().forEach(combo -> {
            combo.reactivateWithStock();
            LOG.info("Combo {} activated again: its default products are active", combo.getId());
        });
    }

    private Ingredient findIngredient(long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ingredient " + id + " not found"));
    }
}
