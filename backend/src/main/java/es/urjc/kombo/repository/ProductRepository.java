package es.urjc.kombo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.model.Ingredient;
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

    // Products that use an ingredient, in their recipe or as an option of a group of ingredients, sorted by name
    // (an ingredient used by them cannot be deleted)
    @Query("""
            select p from Product p
            where exists (select 1 from Product r join r.ingredients q where r = p and key(q) = :ingredient)
               or exists (select 1 from Product g join g.ingredientGroups ig join ig.options o
                          where g = p and o = :ingredient)
            order by p.name
            """)
    List<Product> findUsingIngredient(@Param("ingredient") Ingredient ingredient);

    // Active products with an ingredient whose stock is less than what one unit of the product needs
    @Query("""
            select distinct p from Product p join p.ingredients q
            where p.active = true and key(q).stock < value(q)
            """)
    List<Product> findActiveWithoutStock();

    // Products deactivated because of the stock that have again enough stock of every ingredient (not the kombos:
    // they depend on their products, see ComboRepository)
    @Query("""
            select p from Product p
            where p.outOfStock = true and type(p) <> Combo
              and not exists (select 1 from Product r join r.ingredients q
                              where r = p and key(q).stock < value(q))
            """)
    List<Product> findOutOfStockWithStock();
}
