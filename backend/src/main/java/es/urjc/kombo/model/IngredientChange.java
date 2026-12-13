package es.urjc.kombo.model;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

// A change made by the customer to a product of an order line (or to a product chosen in a kombo): an ingredient
// removed, an extra of its category added, or an ingredient chosen in one of its groups. The names (and the id and
// name of the group) are copied, like in OrderLineChoice, so the past orders do not change.
@Entity
public class IngredientChange {

    public enum Kind { REMOVED, EXTRA, CHOSEN }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Kind kind;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ingredient ingredient;

    private String ingredientName;
    private int units;

    // Only for CHOSEN: the group of the product
    private Long groupId;
    private String groupName;

    protected IngredientChange() {
    }

    private IngredientChange(Kind kind, Ingredient ingredient, int units, IngredientGroup group) {
        this.kind = kind;
        this.ingredient = ingredient;
        this.ingredientName = ingredient.getName();
        this.units = units;
        if (group != null) {
            this.groupId = group.getId();
            this.groupName = group.getName();
        }
    }

    public static IngredientChange removed(Ingredient ingredient) {
        return new IngredientChange(Kind.REMOVED, ingredient, 0, null);
    }

    public static IngredientChange extra(Ingredient ingredient, int units) {
        return new IngredientChange(Kind.EXTRA, ingredient, units, null);
    }

    public static IngredientChange chosen(IngredientGroup group, Ingredient ingredient, int units) {
        return new IngredientChange(Kind.CHOSEN, ingredient, units, group);
    }

    // The changes of a product in the key of the line in the cart, sorted ("" without changes): two products with
    // different changes are two lines
    public static String keyOf(List<IngredientChange> changes) {
        if (changes.isEmpty()) {
            return "";
        }
        return changes.stream().map(IngredientChange::getKey).sorted().collect(Collectors.joining(",", "[", "]"));
    }

    public String getKey() {
        return switch (kind) {
            case REMOVED -> "-" + ingredient.getId();
            case EXTRA -> "+" + ingredient.getId() + "x" + units;
            case CHOSEN -> "g" + groupId + ":" + ingredient.getId() + "x" + units;
        };
    }

    public Long getId() {
        return id;
    }

    public Kind getKind() {
        return kind;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public int getUnits() {
        return units;
    }

    public Long getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }
}
