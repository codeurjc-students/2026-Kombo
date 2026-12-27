package es.urjc.kombo.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.ImageFileDTO;
import es.urjc.kombo.dto.ProductDTO;
import es.urjc.kombo.dto.ProductDetailDTO;
import es.urjc.kombo.service.ProductService;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // GET /api/v1/products?category=Burgers&search=pollo&page=0&size=10&sort=name
    @GetMapping
    public PagedModel<ProductDTO> getProducts(@RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return new PagedModel<>(productService.findActive(category, search, pageable));
    }

    // Recommendations of the cart: the active products that are not in it (exclude), the best-selling ones at this hour
    // of the day first. For example:
    // GET /api/v1/products/recommendations?exclude=1&exclude=4&page=0&size=4
    @GetMapping("/recommendations")
    public PagedModel<ProductDTO> getRecommendations(@RequestParam(defaultValue = "") List<Long> exclude,
            @PageableDefault(size = 4) Pageable pageable) {
        return new PagedModel<>(productService.findRecommended(exclude, pageable));
    }

    @GetMapping("/{id}")
    public ProductDetailDTO getProduct(@PathVariable long id) {
        return productService.findById(id);
    }

    // Returns the picture of the product as binary content, with its type in the Content-Type header
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> getProductImage(@PathVariable long id) {
        ImageFileDTO image = productService.findImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .body(image.content());
    }
}
