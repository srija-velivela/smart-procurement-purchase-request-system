package com.team4.procurement.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.*;
import com.team4.procurement.service.PurchaseOrderService;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {
    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) { this.service = service; }

    @PostMapping("/requests/{requestId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse generate(@PathVariable Long requestId,
            @Valid @RequestBody PurchaseOrderCreateRequest input, Authentication authentication) {
        return service.generate(requestId, input, authentication);
    }

    @GetMapping
    public List<PurchaseOrderResponse> getAll(Authentication authentication) {
        return service.getAll(authentication);
    }

    @GetMapping("/{poId}")
    public PurchaseOrderResponse getOne(@PathVariable Long poId, Authentication authentication) {
        return service.getOne(poId, authentication);
    }

    @PatchMapping("/{poId}/status")
    public PurchaseOrderResponse updateStatus(@PathVariable Long poId,
            @Valid @RequestBody PurchaseOrderStatusRequest input, Authentication authentication) {
        return service.updateStatus(poId, input, authentication);
    }

    @GetMapping("/{poId}/history")
    public List<PurchaseOrderHistoryResponse> getHistory(@PathVariable Long poId, Authentication authentication) {
        return service.getHistory(poId, authentication);
    }
}
