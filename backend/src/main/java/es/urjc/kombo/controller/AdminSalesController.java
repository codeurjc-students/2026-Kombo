package es.urjc.kombo.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.SalesReportDTO;
import es.urjc.kombo.service.SalesService;

// Sales of the restaurant, for the charts of the administrator
@RestController
@RequestMapping("/api/v1/admin/sales")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSalesController {

    private final SalesService salesService;

    public AdminSalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    // Income, expenses and profit of a period (both days included; the last 7 days by default), its sales by day or
    // by hour and its 5 best-selling products. Only the paid orders that were not cancelled. Answers 400 if a date is
    // not valid or from is after to. For example:
    // GET /api/v1/admin/sales?from=2026-12-14&to=2026-12-20&groupBy=DAY
    @GetMapping
    public SalesReportDTO getSales(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") SalesReportDTO.GroupBy groupBy) {
        return salesService.getReport(from, to, groupBy);
    }
}
