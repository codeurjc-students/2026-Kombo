package es.urjc.kombo.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity 
public class Ingredient {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String unit;
    private int stock;
    private int alertLimit;

    // What the restaurant pays for one unit (a gram, a slice...), with 4 decimals because a gram costs less than a
    // cent. Null for the ingredients created before the costs existed.
    @Column(precision = 10, scale = 4)
    private BigDecimal unitCost;

    protected Ingredient(){}

    public Ingredient(String name, String unit, int stock, int alertLimit){
        this.name = name;
        this.unit = unit;
        this.alertLimit = alertLimit;
        this.stock = stock;
        this.unitCost = BigDecimal.ZERO;
    }

    public Ingredient(String name, String unit, int stock, int alertLimit, BigDecimal unitCost) {
        this(name, unit, stock, alertLimit);
        this.unitCost = unitCost;
    }

    // The stock is below the alert limit: the administrator sees it in red in the inventory
    public boolean isLowStock(){
        return stock < alertLimit;
    }

    // There is enough stock to use the amount (in the unit of the ingredient)
    public boolean hasStockFor(int amount) {
        return stock >= amount;
    }

    // An order uses the amount. What a cancelled order used is never given back: the food cannot be used again.
    public void consume(int amount) {
        stock -= amount;
    }

// setters
    public void setName(String name){
        this.name = name;
    }
    public void setUnit(String unit){
        this.unit = unit;
    }
    public void setStock(int stock){
        this.stock = stock;
    }
    public void setAlertLimit(int alertLimit){
        this.alertLimit =alertLimit;
    }
    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

//getters
    public Long getId(){
        return this.id;
    }
    public String getName(){
        return this.name;
    }
    public String getUnit(){
        return this.unit;
    }
    public int getStock(){
        return this.stock;
    }
    public int getAlertLimit(){
        return this.alertLimit;
    }
    public BigDecimal getUnitCost() {
        return unitCost == null ? BigDecimal.ZERO : unitCost;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ingredient other)) {
            return false;
        }
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Ingredient.class.hashCode();
    }
}
