package es.urjc.kombo.model;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyJoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;



@Entity 
public class Product{

    // Sizes of the kombos, drinks and sides. The price of a product is the price of its small size; the medium and
    // large sizes add a supplement that the administrator sets in the settings.
    public enum Size { SMALL, MEDIUM, LARGE }

    // Categories whose products are sold in sizes (deduced from the category, so no column is needed and the
    // products created before keep working)
    public static final Set<String> SIZED_CATEGORIES = Set.of("Combos", "Drinks", "Sides");

        // Categories whose products can be customized: the customer can remove any of their ingredients and add the
    // extras of the category (CategoryExtra). The products of the other categories are customized only with their
    // groups of ingredients (for example the syrup of an ice cream).
    public static final Set<String> CUSTOMIZABLE_CATEGORIES = Set.of("Burgers");

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private BigDecimal price;
    private String description;
    private String category;
    private boolean active = true;

    // Deactivated automatically because an ingredient ran out (InventoryService): it is activated again when the
    // administrator adds stock. A product deactivated by hand by the administrator is not activated automatically.
    private boolean outOfStock;

    @OneToOne (cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Image image;

    @ElementCollection
    @CollectionTable(name = "product_ingredient", joinColumns = @JoinColumn(name = "product_id"))
    @MapKeyJoinColumn(name = "ingredient_id")
    @Column(name = "quantity")
    private Map<Ingredient, Integer> ingredients = new HashMap<>();

        // Groups of ingredients to choose, for example the syrup of an ice cream (empty for most products)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "product_id")
    @OrderBy("id")
    private List<IngredientGroup> ingredientGroups = new ArrayList<>();


    protected Product(){}


    public Product(String name, BigDecimal price, String description, String category){
        this.name=name;
        this.price = price;
        this.description = description;
        this.category = category;
    }

    //getters
    public Long getId() { 
        return id; 
    }
    public String getName() { 
        return name; 
    }
    public BigDecimal getPrice() { 
        return price; 
    }
    public String getDescription() { 
        return description; 
    }
    public String getCategory() { 
        return category; 
    }
    public boolean isActive(){
        return this.active;
    }
    public boolean isOutOfStock() {
        return outOfStock;
    }
    public Image getImage(){
        return this.image;
    }

    //setters
    public void setName(String name){
        this.name=name;
    }
    public void setPrice(BigDecimal price){
        this.price = price;
    }
    public void setDescription(String description){
        this.description=description;
    }
    public void setCategory(String category){
        this.category = category;
    }
    // A change made by the administrator: it is no longer a deactivation because of the stock
    public void setActive(boolean active) {
        this.active =active;
        this.outOfStock = false;
    }

    // An ingredient ran out: the product leaves the menu until there is stock again
    public void deactivateForStock() {
        this.active = false;
        this.outOfStock = true;
    }

    // There is stock again of the ingredients of a product deactivated because of the stock
    public void reactivateWithStock() {
        this.active = true;
        this.outOfStock = false;
    }
    public void setImage(Image image){
        this.image=image;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Product other)) {
            return false;
        }
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Product.class.hashCode();
    }


    public void addIngredient(Ingredient ingredient, int quantity) {
        ingredients.put(ingredient, quantity);
    }

    // The administrator replaces the whole list of ingredients when editing the product
    public void replaceIngredients(Map<Ingredient, Integer> newIngredients) {
        ingredients.clear();
        ingredients.putAll(newIngredients);
    }

    public Map<Ingredient, Integer> getIngredientUsage() {
        return new HashMap<>(ingredients);
    }

    // The ingredients without stock for one unit of the product, sorted by name (empty when it can be made)
    public List<Ingredient> getIngredientsWithoutStock() {
        return ingredients.entrySet().stream()
                .filter(entry -> !entry.getKey().hasStockFor(entry.getValue()))
                .map(Map.Entry::getKey)
                .sorted(Comparator.comparing(Ingredient::getName))
                .toList();
    }

        public List<IngredientGroup> getIngredientGroups() {
        return Collections.unmodifiableList(ingredientGroups);
    }

    public void addIngredientGroup(IngredientGroup group) {
        ingredientGroups.add(group);
    }

    // The administrator replaces the whole list of groups when editing the product (the old ones are deleted)
    public void replaceIngredientGroups(List<IngredientGroup> newGroups) {
        ingredientGroups.clear();
        ingredientGroups.addAll(newGroups);
    }

    // The customer can remove any ingredient of the products of the customizable categories
    public boolean hasRemovableIngredients() {
        return CUSTOMIZABLE_CATEGORIES.contains(category) && !ingredients.isEmpty();
    }

    public boolean hasSizes() {
        return SIZED_CATEGORIES.contains(category);
    }

    // The sizes the customer can choose: none for the products without sizes
    public List<Size> getSizes() {
        return hasSizes() ? List.of(Size.values()) : List.of();
    }

    // A product of a customizable category or with groups of ingredients opens the customization screen (and so does
    // a kombo with choice groups, see Combo). It is a method (not instanceof) so it also works on the lazy proxies of
    // Hibernate, for example the product of an order line.
    public boolean isCustomizable() {
        return CUSTOMIZABLE_CATEGORIES.contains(category) || !ingredientGroups.isEmpty();
    }
}