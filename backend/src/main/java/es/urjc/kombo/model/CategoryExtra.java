package es.urjc.kombo.model;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

// An ingredient that the customer can add to every product of a category (for example bacon to the burgers), with
// the price of each unit, the most units that can be added and the quantity of the ingredient that each unit uses.
// The administrator sets the extras of each category in the settings page.
@Entity
public class CategoryExtra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ingredient ingredient;

    private int quantity;
    private BigDecimal price;
    private int maxUnits;

    protected CategoryExtra() {
    }

    public CategoryExtra(String category, Ingredient ingredient, int quantity, BigDecimal price, int maxUnits) {
        this.category = category;
        this.ingredient = ingredient;
        this.quantity = quantity;
        this.price = price;
        this.maxUnits = maxUnits;
    }

    public Long getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getMaxUnits() {
        return maxUnits;
    }
}