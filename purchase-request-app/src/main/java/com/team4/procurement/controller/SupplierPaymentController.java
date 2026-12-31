package com.team4.procurement.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.SupplierPaymentRequest;
import com.team4.procurement.dto.SupplierPaymentResponse;
import com.team4.procurement.service.SupplierPaymentService;

@RestController
@RequestMapping("/api/purchase-orders/{poId}/payment")
public class SupplierPaymentController {
    private final SupplierPaymentService service;
    public SupplierPaymentController(SupplierPaymentService service){this.service=service;}
    @GetMapping public SupplierPaymentResponse get(@PathVariable Long poId, Authentication auth){return service.get(poId,auth);}
    @PostMapping("/initiate") @ResponseStatus(HttpStatus.CREATED)
    public SupplierPaymentResponse initiate(@PathVariable Long poId,@Valid @RequestBody(required=false) SupplierPaymentRequest input,Authentication auth){return service.initiate(poId,input,auth);}
    @PostMapping("/confirm") public SupplierPaymentResponse confirm(@PathVariable Long poId,@Valid @RequestBody(required=false) SupplierPaymentRequest input,Authentication auth){return service.confirm(poId,input,auth);}
}
