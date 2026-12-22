package es.urjc.kombo.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

@Entity 
public class OrderLine {

    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Product product;

    // Name and price of the product at the time of the purchase: past orders do not change if the product changes
    private String productName;
    private int quantity;
    private BigDecimal unitPrice;

    // Size and supplement paid for it (both null for the products without sizes and for the orders placed before
    // the sizes existed). The unit price already includes the supplement.
    @Enumerated(EnumType.STRING)
    private Product.Size size;
    private BigDecimal sizeSupplement;

    // Products chosen in the slots of a kombo (empty for the rest of the lines)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_line_id")
    @OrderBy("id")
    private List<OrderLineChoice> choices = new ArrayList<>();

    // Changes of the customer in the product (empty for a kombo: its products have their own changes)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_line_id")
    @OrderBy("id")
    private List<IngredientChange> changes = new ArrayList<>();

    // What the changes add to the unit price: the ones of the product and the ones of the products of a kombo (null
    // for the orders placed before the customization existed). The unit price already includes it.
    private BigDecimal customizationSupplement;

    // Cost of the ingredients of one unit when the order was placed (IngredientService.unitCostOf), so the expenses
    // of the past sales do not change with the costs of the inventory. Null for the orders placed before.
    @Column(precision = 10, scale = 4)
    private BigDecimal unitCost;

    protected OrderLine() {
    }

    // A line without size or choices, at the price of the product
    public OrderLine(Product product, int quantity) {
        this(product, quantity, null, null, List.of());
    }

    // A line without changes
    public OrderLine(Product product, int quantity, Product.Size size, BigDecimal sizeSupplement,
            List<OrderLineChoice> choices) {
        this(product, quantity, size, sizeSupplement, choices, List.of(), BigDecimal.ZERO);
    }

    // The supplements are calculated by PricingService (the size once for each unit, also for a kombo) and
    // CustomizationService (changesSupplement: the changes of the product; the products of a kombo bring theirs)
    public OrderLine(Product product, int quantity, Product.Size size, BigDecimal sizeSupplement,
            List<OrderLineChoice> choices, List<IngredientChange> changes, BigDecimal changesSupplement) {
        this.product = product;
        this.productName = product.getName();
        this.quantity = quantity;
        this.size = size;
        this.sizeSupplement = sizeSupplement;
        this.choices.addAll(choices);
        this.changes.addAll(changes);
        this.customizationSupplement = choices.stream().map(OrderLineChoice::getCustomizationSupplement)
                .reduce(changesSupplement, BigDecimal::add);
        BigDecimal price = sizeSupplement == null ? product.getPrice() : product.getPrice().add(sizeSupplement);
        this.unitPrice = price.add(customizationSupplement);
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    // Identity of the line in the cart: the product, the size, the chosen products and the changes sorted. Two equal
    // kombos with different choices (or sizes, or changes) are two lines; the same product with the same size, choices
    // and changes is one line.
    public String getKey() {
        String chosen = choices.stream()
                .map(OrderLineChoice::getKey)
                .sorted()
                .collect(Collectors.joining(","));
        return product.getId() + "|" + (size == null ? "" : size.name()) + "|" + chosen
                + IngredientChange.keyOf(changes);
    }
    

    //getters
    public Long getId(){
        return this.id;
    }
    public Product getProduct(){
        return this.product;
    }
    public String getProductName(){
        return this.productName;
    }
    public int getQuantity(){
        return this.quantity;
    }
    public BigDecimal getUnitPrice(){
        return this.unitPrice;
    }
    public Product.Size getSize() {
        return size;
    }
    public BigDecimal getSizeSupplement() {
        return sizeSupplement;
    }
    public List<OrderLineChoice> getChoices() {
        return Collections.unmodifiableList(choices);
    }
    public List<IngredientChange> getChanges() {
        return Collections.unmodifiableList(changes);
    }
    public BigDecimal getCustomizationSupplement() {
        return customizationSupplement;
    }
    public BigDecimal getUnitCost() {
        return unitCost;
    }

    //setters
    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }
}
