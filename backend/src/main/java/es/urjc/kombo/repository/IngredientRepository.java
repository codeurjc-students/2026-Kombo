package es.urjc.kombo.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.model.Ingredient;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    // Before deleting an ingredient, the changes of the past orders forget it (they keep its name). The persistence
    // context is cleared so that no loaded change keeps pointing to the ingredient.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update IngredientChange c set c.ingredient = null where c.ingredient = :ingredient")
    void detachFromOrders(@Param("ingredient") Ingredient ingredient);

    // Inventory of the employees: the ingredients that ran out first, then the ones below their alert limit and then
    // the rest, each group sorted by name. With lowOnly, only the ones that ran out or are below their alert limit.
    @Query(value = """
            select i from Ingredient i
            where :lowOnly = false or i.stock = 0 or i.stock < i.alertLimit
            order by case when i.stock = 0 then 0 when i.stock < i.alertLimit then 1 else 2 end, i.name, i.id
            """, countQuery = """
            select count(i) from Ingredient i
            where :lowOnly = false or i.stock = 0 or i.stock < i.alertLimit
            """)
    Page<Ingredient> findInventory(@Param("lowOnly") boolean lowOnly, Pageable pageable);
}
