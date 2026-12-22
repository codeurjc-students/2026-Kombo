package es.urjc.kombo.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.dto.ProductSalesPointDTO;
import es.urjc.kombo.dto.SalesPointDTO;
import es.urjc.kombo.dto.SalesReportDTO;
import es.urjc.kombo.dto.SalesSummaryDTO;
import es.urjc.kombo.dto.SalesTotalsDTO;
import es.urjc.kombo.dto.TopProductDTO;
import es.urjc.kombo.repository.OrderRepository;

// Sales of the restaurant for the charts of the administrator. The database filters, adds up and sorts the orders
// (OrderRepository): only the paid ones that were not cancelled, by the date they were placed.
@Service
@Transactional(readOnly = true)
public class SalesService {

    // Best-selling products shown in the charts
    static final int TOP_PRODUCTS = 5;
    // Without dates, the report has the last days until today
    static final int DEFAULT_DAYS = 7;

    private final OrderRepository orderRepository;

    public SalesService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // Both days are included. Without "to" it is today, and without "from" the last DEFAULT_DAYS days until "to".
    public SalesReportDTO getReport(LocalDate from, LocalDate to, SalesReportDTO.GroupBy groupBy) {
        LocalDate lastDay = to == null ? LocalDate.now(ZoneId.systemDefault()) : to;
        LocalDate firstDay = from == null ? lastDay.minusDays(DEFAULT_DAYS - 1L) : from;
        if (firstDay.isAfter(lastDay)) {
            throw new InvalidDateRangeException("from: must not be after to");
        }
        LocalDateTime start = firstDay.atStartOfDay();
        LocalDateTime end = lastDay.plusDays(1).atStartOfDay();

        List<TopProductDTO> topProducts = orderRepository.findTopProducts(start, end, Limit.of(TOP_PRODUCTS));
        List<Long> productIds = topProducts.stream().map(TopProductDTO::productId).toList();
        List<SalesPointDTO> sales;
        List<ProductSalesPointDTO> productSales;
        if (groupBy == SalesReportDTO.GroupBy.HOUR) {
            sales = orderRepository.findSalesByHour(start, end);
            productSales = orderRepository.findProductSalesByHour(start, end, productIds);
        } else {
            sales = orderRepository.findSalesByDay(start, end);
            productSales = orderRepository.findProductSalesByDay(start, end, productIds);
        }
        return new SalesReportDTO(firstDay, lastDay, groupBy, summaryOf(start, end), sales, topProducts, productSales);
    }

    private SalesSummaryDTO summaryOf(LocalDateTime start, LocalDateTime end) {
        SalesTotalsDTO totals = orderRepository.findSalesTotals(start, end);
        // The cost of a line has 4 decimals (a gram of lettuce costs less than a cent)
        BigDecimal expenses = orderRepository.findIngredientCost(start, end).setScale(2, RoundingMode.HALF_UP);
        return new SalesSummaryDTO(totals.orders(), totals.income(), expenses, totals.income().subtract(expenses));
    }
}
