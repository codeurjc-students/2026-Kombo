package es.urjc.kombo.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.ExtraDTO;
import es.urjc.kombo.dto.ExtraRequestDTO;
import es.urjc.kombo.service.CustomizationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Extras of each customizable category (Burgers), set by the administrator
@RestController
@RequestMapping("/api/v1/admin/extras")
@PreAuthorize("hasRole('ADMIN')")
public class AdminExtraController {

    private final CustomizationService customizationService;

    public AdminExtraController(CustomizationService customizationService) {
        this.customizationService = customizationService;
    }

    // GET /api/v1/admin/extras?category=Burgers
    @GetMapping
    public PagedModel<ExtraDTO> getExtras(@RequestParam String category,
            @PageableDefault(size = 50, sort = "ingredient.name") Pageable pageable) {
        return new PagedModel<>(customizationService.findExtras(category, pageable));
    }

    // Replaces every extra of the category (an empty list removes them)
    @PutMapping("/{category}")
    public List<ExtraDTO> replaceExtras(@PathVariable String category,
            @RequestBody @NotNull @Size(max = 30) List<@Valid @NotNull ExtraRequestDTO> extras) {
        return customizationService.replaceExtras(category, extras);
    }
}