package es.urjc.kombo.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

// A product chosen for a slot (choice group) of a kombo in an order line. The id and the name of the slot
// are copied (not a foreign key), like the name of the product: the administrator can change or delete the slots
// of the kombo later and the past orders do not change. The customer can also customize the chosen product
// (changes), which adds customizationSupplement to the price of the kombo.
@Entity
public class OrderLineChoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long groupId;
    private String groupName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Product product;

    private String productName;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_line_choice_id")
    @OrderBy("id")
    private List<IngredientChange> changes = new ArrayList<>();

    private BigDecimal customizationSupplement = BigDecimal.ZERO;

    protected OrderLineChoice() {
    }

    // A product chosen without changes
    public OrderLineChoice(ChoiceGroup group, Product product) {
        this(group, product, List.of(), BigDecimal.ZERO);
    }

    // The changes and their supplement are calculated by CustomizationService
    public OrderLineChoice(ChoiceGroup group, Product product, List<IngredientChange> changes,
            BigDecimal customizationSupplement) {
        this.groupId = group.getId();
        this.groupName = group.getName();
        this.product = product;
        this.productName = product.getName();
        this.changes.addAll(changes);
        this.customizationSupplement = customizationSupplement;
    }

    // Part of the key of the line: the slot, the product and its changes
    public String getKey() {
        return groupId + ":" + product.getId() + IngredientChange.keyOf(changes);
    }

    public Long getId() {
        return id;
    }

    public Long getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public Product getProduct() {
        return product;
    }

    public String getProductName() {
        return productName;
    }

    public List<IngredientChange> getChanges() {
        return Collections.unmodifiableList(changes);
    }

    public BigDecimal getCustomizationSupplement() {
        return customizationSupplement;
    }
}
