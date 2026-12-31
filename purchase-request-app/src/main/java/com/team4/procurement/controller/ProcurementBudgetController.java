package com.team4.procurement.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.dto.*;
import com.team4.procurement.service.ProcurementBudgetService;
import com.team4.procurement.service.AutomaticProcurementService;

@RestController
@RequestMapping("/api/budget")
public class ProcurementBudgetController {
    private final ProcurementBudgetService service;
    private final AutomaticProcurementService automaticProcurementService;
    public ProcurementBudgetController(ProcurementBudgetService service, AutomaticProcurementService automaticProcurementService){this.service=service;this.automaticProcurementService=automaticProcurementService;}
    @GetMapping public ProcurementBudgetResponse get(Authentication auth){return service.getSummary(auth);}
    @PutMapping @ResponseStatus(HttpStatus.OK) public ProcurementBudgetResponse update(@Valid @RequestBody ProcurementBudgetRequest input,Authentication auth){
        service.update(input,auth);
        automaticProcurementService.retryBudgetBlockedRequests(auth.getName());
        return service.getSummary(auth);
    }
}
