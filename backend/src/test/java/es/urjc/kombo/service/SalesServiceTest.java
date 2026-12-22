package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

import es.urjc.kombo.dto.ProductSalesPointDTO;
import es.urjc.kombo.dto.SalesPointDTO;
import es.urjc.kombo.dto.SalesReportDTO;
import es.urjc.kombo.dto.SalesReportDTO.GroupBy;
import es.urjc.kombo.dto.SalesTotalsDTO;
import es.urjc.kombo.dto.TopProductDTO;
import es.urjc.kombo.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class SalesServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private SalesService salesService;

    @BeforeEach
    void setUp() {
        lenient().when(orderRepository.findSalesTotals(any(), any()))
                .thenReturn(new SalesTotalsDTO(3, new BigDecimal("40.00")));
        lenient().when(orderRepository.findIngredientCost(any(), any())).thenReturn(new BigDecimal("12.3456"));
        lenient().when(orderRepository.findTopProducts(any(), any(), any()))
                .thenReturn(List.of(new TopProductDTO(5L, "Cola", 4)));
    }

    @Test
    void theProfitIsTheIncomeWithoutTheCostOfTheIngredients() {
        SalesReportDTO report = salesService.getReport(MONDAY, SUNDAY, GroupBy.DAY);

        assertThat(report.summary().orders()).isEqualTo(3);
        assertThat(report.summary().income()).isEqualByComparingTo("40.00");
        assertThat(report.summary().expenses()).isEqualTo(new BigDecimal("12.35"));
        assertThat(report.summary().profit()).isEqualTo(new BigDecimal("27.65"));
    }

    @Test
    void theReportByDayIncludesBothDays() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 14, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 21, 0, 0);
        SalesPointDTO sales = new SalesPointDTO(MONDAY, 3, new BigDecimal("40.00"));
        ProductSalesPointDTO colas = new ProductSalesPointDTO(5L, MONDAY, 4);
        when(orderRepository.findSalesByDay(start, end)).thenReturn(List.of(sales));
        when(orderRepository.findProductSalesByDay(start, end, List.of(5L))).thenReturn(List.of(colas));

        SalesReportDTO report = salesService.getReport(MONDAY, SUNDAY, GroupBy.DAY);

        assertThat(report.sales()).containsExactly(sales);
        assertThat(report.productSales()).containsExactly(colas);
        verify(orderRepository).findTopProducts(start, end, Limit.of(5));
        verify(orderRepository, never()).findSalesByHour(any(), any());
    }

    @Test
    void theReportByHourUsesTheHoursOfTheDay() {
        SalesPointDTO sales = new SalesPointDTO(14, 3, new BigDecimal("40.00"));
        ProductSalesPointDTO colas = new ProductSalesPointDTO(5L, 14, 4);
        when(orderRepository.findSalesByHour(any(), any())).thenReturn(List.of(sales));
        when(orderRepository.findProductSalesByHour(any(), any(), any())).thenReturn(List.of(colas));

        SalesReportDTO report = salesService.getReport(MONDAY, MONDAY, GroupBy.HOUR);

        assertThat(report.sales()).containsExactly(sales);
        assertThat(report.productSales()).containsExactly(colas);
        verify(orderRepository, never()).findSalesByDay(any(), any());
    }

    @Test
    void withoutDatesTheReportHasTheLastSevenDays() {
        SalesReportDTO report = salesService.getReport(null, null, GroupBy.DAY);

        assertThat(report.from()).isEqualTo(report.to().minusDays(6));
        assertThat(salesService.getReport(null, SUNDAY, GroupBy.DAY).from()).isEqualTo(MONDAY);
    }

    @Test
    void aPeriodThatEndsBeforeItStartsIsNotValid() {
        assertThatThrownBy(() -> salesService.getReport(SUNDAY, MONDAY, GroupBy.DAY))
                .isInstanceOf(InvalidDateRangeException.class);
        verifyNoInteractions(orderRepository);
    }
}
