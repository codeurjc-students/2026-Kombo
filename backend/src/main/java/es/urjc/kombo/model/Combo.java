package es.urjc.kombo.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

// A kombo: a list of choice groups (slots) where the customer chooses the products, for example the burger, the side
// and the drink. A slot with a single option works as a fixed product.
@Entity
public class Combo extends Product {

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "combo_id")
    @OrderBy("id")
    private List<ChoiceGroup> choiceGroups = new ArrayList<>();

    protected Combo() {
    }

    public Combo(String name, BigDecimal price, String description, String category) {
        super(name, price, description, category);
    }

    public void addChoiceGroup(ChoiceGroup group) {
        choiceGroups.add(group);
    }

    // The administrator replaces the whole list of slots when editing the kombo (the old ones are deleted)
    public void replaceChoiceGroups(List<ChoiceGroup> newGroups) {
        choiceGroups.clear();
        choiceGroups.addAll(newGroups);
    }

    public List<ChoiceGroup> getChoiceGroups() {
        return Collections.unmodifiableList(choiceGroups);
    }

    @Override
    public boolean isCustomizable() {
        return !choiceGroups.isEmpty();
    }

    // Units of the kombo: the products chosen in every slot (at least 2)
    public int getTotalUnits() {
        return choiceGroups.stream().mapToInt(ChoiceGroup::getNumberOfChoices).sum();
    }

    // Ingredients of the default product of each slot, as many times as products are chosen in it
    @Override
    public Map<Ingredient, Integer> getIngredientUsage() {
        Map<Ingredient, Integer> usage = super.getIngredientUsage();
        choiceGroups.forEach(group -> group.getDefaultProduct().getIngredientUsage().forEach((ingredient, amount) ->
                usage.merge(ingredient, amount * group.getNumberOfChoices(), Integer::sum)));
        return usage;
    }
}
