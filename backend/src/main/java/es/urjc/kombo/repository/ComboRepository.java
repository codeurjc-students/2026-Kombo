package es.urjc.kombo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Product;

public interface ComboRepository extends JpaRepository<Combo, Long> {

    // Active kombos with a slot that has the product among its chosen options or as its default product. A drink
    // that is only an option because of "Todas las bebidas" (and is not a default) is not here: it can be
    // deactivated and simply stops being offered.
    @Query("""
            select distinct c from Combo c join c.choiceGroups g left join g.options option
            where c.active = true and (option = :product or g.defaultProduct = :product)
            order by c.name
            """)
    List<Combo> findActiveCombosWithOption(@Param("product") Product product);

    // Active kombos with a slot whose default product is deactivated (it ran out of stock): they leave the menu too
    @Query("""
            select distinct c from Combo c join c.choiceGroups g
            where c.active = true and g.defaultProduct.active = false
            """)
    List<Combo> findActiveWithInactiveDefault();

    // Kombos deactivated because of the stock whose default products are all active again
    @Query("""
            select c from Combo c
            where c.outOfStock = true
              and not exists (select 1 from Combo k join k.choiceGroups g
                              where k = c and g.defaultProduct.active = false)
            """)
    List<Combo> findOutOfStockWithActiveDefaults();
}
