package es.urjc.kombo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

// A product chosen for a slot (choice group) of a kombo in an order line. The id and the name of the slot
// are copied (not a foreign key), like the name of the product: the administrator can change or delete the slots
// of the kombo later and the past orders do not change.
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

    protected OrderLineChoice() {
    }

    public OrderLineChoice(ChoiceGroup group, Product product) {
        this.groupId = group.getId();
        this.groupName = group.getName();
        this.product = product;
        this.productName = product.getName();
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
}
