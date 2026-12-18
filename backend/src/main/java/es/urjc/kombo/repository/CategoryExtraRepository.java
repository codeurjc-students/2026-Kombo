package es.urjc.kombo.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.Ingredient;

public interface CategoryExtraRepository extends JpaRepository<CategoryExtra, Long> {

    // The extras of a category sorted by the name of their ingredient (the product detail of the menu)
    List<CategoryExtra> findByCategoryOrderByIngredientName(String category);

    // The extras of a category, one page at a time (the settings page of the administrator)
    Page<CategoryExtra> findByCategory(String category, Pageable pageable);

    void deleteByCategory(String category);

    // The categories that have an ingredient as an extra (an ingredient used by them cannot be deleted)
    @Query("select distinct e.category from CategoryExtra e where e.ingredient = :ingredient order by e.category")
    List<String> findCategoriesWithIngredient(@Param("ingredient") Ingredient ingredient);
}
