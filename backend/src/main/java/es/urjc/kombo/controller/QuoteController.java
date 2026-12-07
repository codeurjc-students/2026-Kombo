package es.urjc.kombo.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.urjc.kombo.dto.QuoteDTO;
import es.urjc.kombo.dto.QuoteRequestDTO;
import es.urjc.kombo.service.PricingService;
import jakarta.validation.Valid;

// Prices of a cart, calculated by the server (the client never calculates them): the cart, the customization screen
// of the kombos and "Repetir pedido" use it. Public, like the cart. Nothing is saved: it answers 200 with the lines
// priced, the choices checked (or replaced by the defaults) and the warnings for the customer.
@RestController
@RequestMapping("/api/v1/quotes")
public class QuoteController {

    private final PricingService pricingService;

    public QuoteController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping
    public QuoteDTO quote(@Valid @RequestBody QuoteRequestDTO request) {
        return pricingService.quote(request);
    }
}
