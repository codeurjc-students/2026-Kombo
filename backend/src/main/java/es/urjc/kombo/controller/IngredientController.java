package es.urjc.kombo.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.service.IngredientService;

// Inventory for the employees (and the administrator): the stock left of each ingredient, read only, with the ones
// that need stock first. The administrator changes the inventory with /api/v1/admin/ingredients.
@RestController
@RequestMapping("/api/v1/ingredients")
@PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    // The ingredients that ran out first, then the ones below their alert limit and then the rest, each group sorted by
    // name, one page at a time; ?lowStock=true returns only the ones that ran out or are below their alert limit.
    // The order is always this one (sort is ignored).
    @GetMapping
    public PagedModel<IngredientDTO> getIngredients(@RequestParam(defaultValue = "false") boolean lowStock,
            @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(ingredientService.findInventory(lowStock, pageable.getPageNumber(),
                pageable.getPageSize()));
    }
}
