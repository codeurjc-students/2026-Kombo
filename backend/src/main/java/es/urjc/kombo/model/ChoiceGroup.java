package es.urjc.kombo.model;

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

// A "slot" of a kombo, for example "Bebida": the customer chooses numberOfChoices products among its options.
// The options are chosen by the administrator in the form of the kombo, or they are every active drink at each
// moment (allDrinks, also the ones created later; then no list is stored). The default product is chosen when the
// customer does not change it.
@Entity
public class ChoiceGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private int numberOfChoices = 1;

    private boolean allDrinks;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Product defaultProduct;

    @ManyToMany
    @JoinTable(name = "choice_group_option", joinColumns = @JoinColumn(name = "choice_group_id"),
            inverseJoinColumns = @JoinColumn(name = "product_id"))
    private List<Product> options = new ArrayList<>();

    protected ChoiceGroup() {
    }

    // With allDrinks the list of options is ignored: the options are the active drinks
    public ChoiceGroup(String name, int numberOfChoices, boolean allDrinks, List<Product> options,
            Product defaultProduct) {
        this.name = name;
        this.numberOfChoices = numberOfChoices;
        this.allDrinks = allDrinks;
        this.defaultProduct = defaultProduct;
        if (!allDrinks) {
            this.options.addAll(options);
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getNumberOfChoices() {
        return numberOfChoices;
    }

    public boolean isAllDrinks() {
        return allDrinks;
    }

    public Product getDefaultProduct() {
        return defaultProduct;
    }

    // The stored options (empty with allDrinks): use ChoiceGroupService.optionsOf for the options of each moment
    public List<Product> getOptions() {
        return Collections.unmodifiableList(options);
    }
}
