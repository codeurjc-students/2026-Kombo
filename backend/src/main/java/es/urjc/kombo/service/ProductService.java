package es.urjc.kombo.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import es.urjc.kombo.dto.AdminProductDTO;
import es.urjc.kombo.dto.ComboRequestDTO;
import es.urjc.kombo.dto.ImageFileDTO;
import es.urjc.kombo.dto.IngredientQuantityDTO;
import es.urjc.kombo.dto.ProductDTO;
import es.urjc.kombo.dto.ProductDetailDTO;
import es.urjc.kombo.dto.ProductMapper;
import es.urjc.kombo.dto.ProductReferenceDTO;
import es.urjc.kombo.dto.ProductRequestDTO;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Image;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.ComboRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.ProductRepository;

// The menu (active products and kombos, for everyone) and its management by the administrator. Products are never
// deleted, because the orders keep a reference to them: the administrator deactivates them instead.
@Service
public class ProductService {

    // Category of every kombo (the code calls them combos)
    public static final String COMBOS = "Combos";
    // The recommendations use the sales of the last days, so they follow the changes of the menu and of the customers
    static final int RECOMMENDATION_DAYS = 30;

    private final ProductRepository productRepository;
    private final ComboRepository comboRepository;
    private final IngredientRepository ingredientRepository;
    private final ProductMapper productMapper;
    private final ImageService imageService;
    private final ChoiceGroupService choiceGroupService;
    private final CustomizationService customizationService;
    private final IngredientService ingredientService;

    public ProductService(ProductRepository productRepository, ComboRepository comboRepository,
            IngredientRepository ingredientRepository, ProductMapper productMapper, ImageService imageService,
            ChoiceGroupService choiceGroupService, CustomizationService customizationService,
            IngredientService ingredientService) {
        this.productRepository = productRepository;
        this.comboRepository = comboRepository;
        this.ingredientRepository = ingredientRepository;
        this.productMapper = productMapper;
        this.imageService = imageService;
        this.choiceGroupService = choiceGroupService;
        this.customizationService = customizationService;
        this.ingredientService = ingredientService;
    }

    // Active products of the menu, optionally filtered by category and by a text of the name, one page at a time.
    // A blank filter is the same as no filter.
    @Transactional(readOnly = true)
    public Page<ProductDTO> findActive(String category, String search, Pageable pageable) {
        return productRepository.findActive(blankToNull(category), blankToNull(search), pageable)
                .map(productMapper::toBasicDTO);
    }

    // Recommendations of the cart: the active products that are not in it (excludedIds), the best-selling ones at this
    // hour of the day first. The order is always the one of the sales, so the sort of the Pageable is not used.
    @Transactional(readOnly = true)
    public Page<ProductDTO> findRecommended(Collection<Long> excludedIds, Pageable pageable) {
        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
        return productRepository.findRecommended(excludedIds, now.getHour(), now.minusDays(RECOMMENDATION_DAYS), now,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                .map(productMapper::toBasicDTO);
    }

    // The mapping runs inside the transaction because the ingredients, the products and the slots of a combo are
    // loaded lazily. The options of the slots are resolved at this moment (ChoiceGroupService), and the extras are the
    // ones of the category of the product.
    @Transactional(readOnly = true)
    public ProductDetailDTO findById(long id) {
        Product product = findActiveProduct(id);
        return productMapper.toDetailDTO(product, choiceGroupService, customizationService.extrasOf(product));
    }

    // The image is read inside the transaction because its binary content (Blob) is only available while it is open
    @Transactional(readOnly = true)
    public ImageFileDTO findImage(long id) {
        return toImageFile(findActiveProduct(id), id);
    }

    // Management: active and inactive products and kombos, with the optional filters active and combo
    @Transactional(readOnly = true)
    public Page<AdminProductDTO> findForManagement(Boolean active, Boolean combo, Pageable pageable) {
        return productRepository.findForManagement(active, combo, pageable).map(this::toAdminDTO);
    }

    // Management: a product or kombo, also when it is not active
    @Transactional(readOnly = true)
    public AdminProductDTO findForManagement(long id) {
        return toAdminDTO(findProduct(id));
    }

    @Transactional(readOnly = true)
    public ImageFileDTO findImageForManagement(long id) {
        return toImageFile(findProduct(id), id);
    }

    // Creates an active product (not a kombo) with its ingredients and its groups of ingredients. It is
    // deactivated at once if there is not stock of its ingredients for one unit.
    @Transactional
    public AdminProductDTO createProduct(ProductRequestDTO request) {
        Product product = new Product(request.name().trim(), request.price(), blankToNull(request.description()),
                request.category());
        product.replaceIngredients(findIngredients(request.ingredients()));
        product.replaceIngredientGroups(customizationService.createGroups(request.ingredientGroups()));
        Product saved = productRepository.save(product);
        ingredientService.refreshAvailability();
        return toAdminDTO(saved);
    }

    // Changes a product (not a kombo) and replaces its ingredients and its groups of ingredients. The orders already
    // placed keep the name and price they had.
    @Transactional
    public AdminProductDTO updateProduct(long id, ProductRequestDTO request) {
        Product product = findProduct(id);
        if (product instanceof Combo) {
            throw new InvalidProductException("Product " + id + " is a combo: change it with /api/v1/admin/combos");
        }
        product.setName(request.name().trim());
        product.setPrice(request.price());
        product.setDescription(blankToNull(request.description()));
        product.setCategory(request.category());
        product.replaceIngredients(findIngredients(request.ingredients()));
        product.replaceIngredientGroups(customizationService.createGroups(request.ingredientGroups()));
        ingredientService.refreshAvailability();
        return toAdminDTO(product);
    }

    // Creates an active kombo with its slots (choice groups) and the price written by the administrator
    @Transactional
    public AdminProductDTO createCombo(ComboRequestDTO request) {
        Combo combo = new Combo(request.name().trim(), request.price(), blankToNull(request.description()), COMBOS);
        setContents(combo, request);
        return toAdminDTO(comboRepository.save(combo));
    }

    @Transactional
    public AdminProductDTO updateCombo(long id, ComboRequestDTO request) {
        Combo combo = comboRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Combo " + id + " not found"));
        combo.setName(request.name().trim());
        combo.setPrice(request.price());
        combo.setDescription(blankToNull(request.description()));
        setContents(combo, request);
        return toAdminDTO(combo);
    }

    // Slots of a kombo: the choices of every slot are at least 2 units
    private void setContents(Combo combo, ComboRequestDTO request) {
        combo.replaceChoiceGroups(choiceGroupService.createGroups(request.choiceGroups()));
        if (combo.getTotalUnits() < 2) {
            throw new InvalidProductException("choiceGroups: a combo has at least 2 units (the choices of its "
                    + "slots)");
        }
    }

    // Activates or deactivates a product or a kombo. A product cannot be deactivated while it is an option chosen by
    // the administrator in a slot of an active kombo, or the default product of a slot; a drink that is only an
    // option because of "Todas las bebidas" can. A kombo cannot be activated while the default product of a slot is
    // deactivated, or while a slot has no active option left (a deactivated option is simply not offered). Both
    // answer 409 with the names of the deactivated products. A product cannot be activated without stock of its
    // ingredients for one unit (409 with the ingredients).
    @Transactional
    public AdminProductDTO changeActive(long id, boolean active) {
        Product product = findProduct(id);
        if (active && !product.isActive() && !product.getIngredientsWithoutStock().isEmpty()) {
            throw new OutOfStockException("The product has ingredients without stock",
                    product.getIngredientsWithoutStock());
        }
        if (!active && product.isActive() && !(product instanceof Combo)) {
            List<ProductReferenceDTO> combos = distinctByName(
                    comboRepository.findActiveCombosWithOption(product).stream());
            if (!combos.isEmpty()) {
                throw new ProductInUseException("The product is in active combos", combos);
            }
        }
        if (active && !product.isActive() && product instanceof Combo combo) {
            List<ProductReferenceDTO> inactive = distinctByName(
                    combo.getChoiceGroups().stream().flatMap(ProductService::blockingProducts));
            if (!inactive.isEmpty()) {
                throw new ProductInUseException("The combo includes deactivated products", inactive);
            }
        }
        product.setActive(active);
        return toAdminDTO(product);
    }

    // Uploads or replaces the picture of a product or kombo (10 MB at most; the previous one is deleted:
    // orphanRemoval). flush saves the new picture now, so the answer already has its id.
    @Transactional
    public AdminProductDTO updateImage(long id, MultipartFile file) {
        Product product = findProduct(id);
        product.setImage(imageService.createImage(file, product.getName(), ImageService.PRODUCT_PICTURE_MAX_SIZE));
        productRepository.flush();
        return toAdminDTO(product);
    }

    private Map<Ingredient, Integer> findIngredients(List<IngredientQuantityDTO> items) {
        Map<Ingredient, Integer> ingredients = new LinkedHashMap<>();
        Set<Long> ids = new HashSet<>();
        for (IngredientQuantityDTO item : items) {
            if (!ids.add(item.ingredientId())) {
                throw new InvalidProductException("ingredients: ingredient " + item.ingredientId() + " is repeated");
            }
            Ingredient ingredient = ingredientRepository.findById(item.ingredientId())
                    .orElseThrow(() -> new InvalidProductException(
                            "ingredients: ingredient " + item.ingredientId() + " does not exist"));
            ingredients.put(ingredient, item.quantity());
        }
        return ingredients;
    }

    private ImageFileDTO toImageFile(Product product, long id) {
        Image image = product.getImage();
        if (image == null) {
            throw new ResourceNotFoundException("Product " + id + " has no image");
        }
        return imageService.toFile(image);
    }

    private Product findActiveProduct(long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
    }

    private Product findProduct(long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found"));
    }

    private AdminProductDTO toAdminDTO(Product product) {
        return productMapper.toAdminDTO(product, choiceGroupService);
    }

    // The deactivated products that keep a slot from being offered: its default product, or every option when none
    // is active (with "Todas las bebidas" the options are the active drinks of each moment)
    private static Stream<Product> blockingProducts(ChoiceGroup group) {
        if (!group.getDefaultProduct().isActive()) {
            return Stream.of(group.getDefaultProduct());
        }
        if (!group.isAllDrinks() && group.getOptions().stream().noneMatch(Product::isActive)) {
            return group.getOptions().stream();
        }
        return Stream.empty();
    }

    // Each product once (equals by id), sorted by name
    private static List<ProductReferenceDTO> distinctByName(Stream<? extends Product> products) {
        return products.distinct().map(ProductService::toReference)
                .sorted(Comparator.comparing(ProductReferenceDTO::name)).toList();
    }

    private static ProductReferenceDTO toReference(Product product) {
        return new ProductReferenceDTO(product.getId(), product.getName());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
