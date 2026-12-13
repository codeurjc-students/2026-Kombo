package es.urjc.kombo.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import es.urjc.kombo.model.CategoryExtra;

public interface CategoryExtraRepository extends JpaRepository<CategoryExtra, Long> {

    // The extras of a category sorted by the name of their ingredient (the product detail of the menu)
    List<CategoryExtra> findByCategoryOrderByIngredientName(String category);

    // The extras of a category, one page at a time (the settings page of the administrator)
    Page<CategoryExtra> findByCategory(String category, Pageable pageable);

    void deleteByCategory(String category);
}