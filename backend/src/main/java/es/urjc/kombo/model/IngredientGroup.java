package es.urjc.kombo.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;

// A group of ingredients of a product where the customer chooses which ones and how many, for example the "Sirope"
// of an ice cream: chocolate, caramel or strawberry. includedUnits units are included in the price of the product;
// each unit above them adds extraPrice, up to maxUnits units in total. quantity is what each unit uses of its
// ingredient. Without changes, the product has includedUnits units of the default ingredient.
@Entity
public class IngredientGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private int includedUnits;
    private int maxUnits;
    private BigDecimal extraPrice;
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ingredient defaultIngredient;

    @ManyToMany
    @JoinTable(name = "ingredient_group_option", joinColumns = @JoinColumn(name = "ingredient_group_id"),
            inverseJoinColumns = @JoinColumn(name = "ingredient_id"))
    @OrderBy("name")
    private List<Ingredient> options = new ArrayList<>();

    protected IngredientGroup() {
    }

    public IngredientGroup(String name, int includedUnits, int maxUnits, BigDecimal extraPrice, int quantity,
            List<Ingredient> options, Ingredient defaultIngredient) {
        this.name = name;
        this.includedUnits = includedUnits;
        this.maxUnits = maxUnits;
        this.extraPrice = extraPrice;
        this.quantity = quantity;
        this.options.addAll(options);
        this.defaultIngredient = defaultIngredient;
    }

    // Price of the units chosen in the group: only the units above the included ones are paid
    public BigDecimal supplementFor(int units) {
        return extraPrice.multiply(BigDecimal.valueOf(Math.max(0, units - includedUnits)));
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getIncludedUnits() {
        return includedUnits;
    }

    public int getMaxUnits() {
        return maxUnits;
    }

    public BigDecimal getExtraPrice() {
        return extraPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public Ingredient getDefaultIngredient() {
        return defaultIngredient;
    }

    public List<Ingredient> getOptions() {
        return Collections.unmodifiableList(options);
    }
}