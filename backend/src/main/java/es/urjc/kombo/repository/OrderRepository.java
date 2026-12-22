package es.urjc.kombo.repository;



import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Pageable;  
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.urjc.kombo.dto.ProductSalesPointDTO;
import es.urjc.kombo.dto.SalesPointDTO;
import es.urjc.kombo.dto.SalesTotalsDTO;
import es.urjc.kombo.dto.TopProductDTO;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.User;
import es.urjc.kombo.model.Order.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long>  {

    // Orders counted as sales: paid, not cancelled and placed from :start (included) to :end (not included)
    String SOLD_ORDERS = " where o.paid = true and o.status <> CANCELLED"
            + " and o.createdAt >= :start and o.createdAt < :end";

    Page<Order> findByUserOrderByCreatedAtDesc(User user, Pageable pageable );
    Optional<Order> findFirstByUserOrderByCreatedAtDesc(User user);

    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

    // Orders in any of the statuses, one page at a time with the order of the Pageable (for example, oldest first)
    Page<Order> findByStatusIn(Collection<OrderStatus> statuses, Pageable pageable);

    // The same, only with the orders placed from a date and time
    Page<Order> findByStatusInAndCreatedAtGreaterThanEqual(Collection<OrderStatus> statuses, LocalDateTime since,
            Pageable pageable);

    Page<Order> findByCreatedAtGreaterThanEqual(LocalDateTime since, Pageable pageable);

    // When a customer deletes their account their orders are kept for the sales, without the customer data
    @Modifying
    @Query("update Order o set o.user = null, o.customerName = null, o.customerEmail = null, o.customerPhone = null"
            + " where o.user = :user")
    int anonymizeOrdersOf(@Param("user") User user);

    // Sales (SalesService). The database adds up, groups and sorts the orders.

    @Query("select new es.urjc.kombo.dto.SalesTotalsDTO(count(o), coalesce(sum(o.total), 0)) from Order o"
            + SOLD_ORDERS)
    SalesTotalsDTO findSalesTotals(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Cost of the ingredients of the orders (the lines placed before the costs existed have none)
    @Query("select coalesce(sum(l.unitCost * l.quantity), 0) from Order o join o.lines l" + SOLD_ORDERS)
    BigDecimal findIngredientCost(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("select new es.urjc.kombo.dto.SalesPointDTO(cast(o.createdAt as LocalDate), count(o), sum(o.total))"
            + " from Order o" + SOLD_ORDERS
            + " group by cast(o.createdAt as LocalDate) order by cast(o.createdAt as LocalDate)")
    List<SalesPointDTO> findSalesByDay(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("select new es.urjc.kombo.dto.SalesPointDTO(hour(o.createdAt), count(o), sum(o.total))"
            + " from Order o" + SOLD_ORDERS + " group by hour(o.createdAt) order by hour(o.createdAt)")
    List<SalesPointDTO> findSalesByHour(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Products with more units sold, the best-selling first. A kombo counts as one product, not as the products
    // chosen in it.
    @Query("select new es.urjc.kombo.dto.TopProductDTO(p.id, p.name, sum(l.quantity))"
            + " from Order o join o.lines l join l.product p" + SOLD_ORDERS
            + " group by p.id, p.name order by sum(l.quantity) desc, p.name")
    List<TopProductDTO> findTopProducts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
            Limit limit);

    @Query("select new es.urjc.kombo.dto.ProductSalesPointDTO(p.id, cast(o.createdAt as LocalDate), sum(l.quantity))"
            + " from Order o join o.lines l join l.product p" + SOLD_ORDERS + " and p.id in :productIds"
            + " group by cast(o.createdAt as LocalDate), p.id order by cast(o.createdAt as LocalDate), p.id")
    List<ProductSalesPointDTO> findProductSalesByDay(@Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("productIds") Collection<Long> productIds);

    @Query("select new es.urjc.kombo.dto.ProductSalesPointDTO(p.id, hour(o.createdAt), sum(l.quantity))"
            + " from Order o join o.lines l join l.product p" + SOLD_ORDERS + " and p.id in :productIds"
            + " group by hour(o.createdAt), p.id order by hour(o.createdAt), p.id")
    List<ProductSalesPointDTO> findProductSalesByHour(@Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("productIds") Collection<Long> productIds);

}
