
package com.team4.procurement.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.team4.procurement.dto.SupportQueryRequest;
import com.team4.procurement.dto.SupportQueryResponse;
import com.team4.procurement.dto.SupportQueryResponseRequest;
import com.team4.procurement.service.SupportQueryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/support-queries")
public class SupportQueryController {

    private final SupportQueryService queryService;

    public SupportQueryController(SupportQueryService queryService) {
        this.queryService = queryService;
    }

    // Submit a support query
    @PostMapping
    public SupportQueryResponse submitQuery(
            @Valid @RequestBody SupportQueryRequest request,
            Authentication authentication) {

        return queryService.submitQuery(request, authentication);
    }

    // Users see their own queries; Admin sees all queries
    @GetMapping
    public List<SupportQueryResponse> getQueries(
            Authentication authentication) {

        return queryService.getQueries(authentication);
    }

    // Admin replies and updates query status
    @PutMapping("/{queryId}/response")
    public SupportQueryResponse updateResponse(
            @PathVariable Long queryId,
            @Valid @RequestBody SupportQueryResponseRequest request) {

        return queryService.updateQueryResponse(queryId, request);
    }
}
