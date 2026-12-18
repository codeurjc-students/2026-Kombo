package es.urjc.kombo.repository;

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
}
