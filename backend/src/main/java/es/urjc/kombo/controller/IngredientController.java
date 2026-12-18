package es.urjc.kombo.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.service.IngredientService;

// Inventory for the employees (and the administrator): the stock left of each ingredient, read only. The
// administrator changes the inventory with /api/v1/admin/ingredients.
@RestController
@RequestMapping("/api/v1/ingredients")
@PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN')")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    // Sorted by name, one page at a time
    @GetMapping
    public PagedModel<IngredientDTO> getIngredients(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return new PagedModel<>(ingredientService.findAll(pageable));
    }
}
