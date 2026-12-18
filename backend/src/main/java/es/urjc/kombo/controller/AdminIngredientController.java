package es.urjc.kombo.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.dto.IngredientRequestDTO;
import es.urjc.kombo.dto.IngredientStockDTO;
import es.urjc.kombo.service.IngredientService;
import jakarta.validation.Valid;

// Inventory of ingredients (administrator): the list with the stock left, and creating, changing and deleting
// ingredients. The orders take their ingredients from the stock (IngredientService).
@RestController
@RequestMapping("/api/v1/admin/ingredients")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIngredientController {

    private final IngredientService ingredientService;

    public AdminIngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    // Sorted by name; the product form asks for one page big enough for every ingredient (?size=100)
    @GetMapping
    public PagedModel<IngredientDTO> getIngredients(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return new PagedModel<>(ingredientService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public IngredientDTO getIngredient(@PathVariable long id) {
        return ingredientService.findById(id);
    }

    // Answers 201 with the new ingredient and its URL in the Location header, and 400 if the data is not valid
    @PostMapping
    public ResponseEntity<IngredientDTO> createIngredient(@Valid @RequestBody IngredientRequestDTO request) {
        IngredientDTO ingredient = ingredientService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(ingredient.id()).toUri();
        return ResponseEntity.created(location).body(ingredient);
    }

    @PutMapping("/{id}")
    public IngredientDTO updateIngredient(@PathVariable long id, @Valid @RequestBody IngredientRequestDTO request) {
        return ingredientService.update(id, request);
    }

    // Only the stock left, written in the list of the inventory
    @PatchMapping("/{id}")
    public IngredientDTO updateStock(@PathVariable long id, @Valid @RequestBody IngredientStockDTO request) {
        return ingredientService.updateStock(id, request.stock());
    }

    // Answers 204, and 409 with the products and categories that use the ingredient
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteIngredient(@PathVariable long id) {
        ingredientService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
