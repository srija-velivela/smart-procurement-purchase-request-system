package com.team4.procurement.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.*;
import com.team4.procurement.service.SupplierProductReviewService;

@RestController
@RequestMapping("/api/supplier-reviews")
public class SupplierProductReviewController {
    private final SupplierProductReviewService service;
    public SupplierProductReviewController(SupplierProductReviewService service) { this.service = service; }

    @PostMapping("/purchase-orders/{poId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierProductReviewResponse submit(@PathVariable Long poId,
            @Valid @RequestBody SupplierProductReviewRequest input, Authentication auth) {
        return service.submit(poId, input, auth);
    }

    @GetMapping("/my-purchase-orders")
    public List<Long> myReviewedPurchaseOrders(Authentication auth) { return service.myReviewedPurchaseOrders(auth); }

    @GetMapping("/performance")
    public List<SupplierPerformanceResponse> performance(Authentication auth) { return service.performance(auth); }

    @GetMapping
    public List<SupplierProductReviewResponse> all(Authentication auth) { return service.allReviews(auth); }
}
