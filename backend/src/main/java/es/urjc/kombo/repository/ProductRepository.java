package es.urjc.kombo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.model.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // The active products of the menu. Each filter is optional (null): the category, and a text contained in the
    // name (the collation of the database ignores upper case and accents)
    @Query("""
            select p from Product p
            where p.active = true
              and (:category is null or lower(p.category) = lower(:category))
              and (:search is null or lower(p.name) like lower(concat('%', :search, '%')))
            """)
    Page<Product> findActive(@Param("category") String category, @Param("search") String search,
            Pageable pageable);

    Optional<Product> findByIdAndActiveTrue(Long id);

    // The active products of a category sorted by name (the options of a "Todas las bebidas" slot)
    List<Product> findByActiveTrueAndCategoryOrderByName(String category);

    // Management of the administrator: active and inactive products and kombos. Each filter is optional (null):
    // active (true or false) and combo (true: only kombos; false: only products that are not kombos).
    @Query("""
            select p from Product p
            where (:active is null or p.active = :active)
              and (:combo is null or (:combo = true and type(p) = Combo) or (:combo = false and type(p) <> Combo))
            """)
    Page<Product> findForManagement(@Param("active") Boolean active, @Param("combo") Boolean combo,
            Pageable pageable);
}
