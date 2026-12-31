
package com.team4.procurement.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.team4.procurement.dto.AnalyticsDashboardResponse;
import com.team4.procurement.dto.AnalyticsReportResponse;
import com.team4.procurement.service.AnalyticsService;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public AnalyticsDashboardResponse getDashboard(
            Authentication authentication) {

        return analyticsService.getDashboard(authentication);
    }

    @GetMapping("/reports")
    public AnalyticsReportResponse getReport(
            @RequestParam String reportType,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            Authentication authentication) {

        return analyticsService.getReport(
                reportType,
                fromDate,
                toDate,
                department,
                status,
                category,
                authentication
        );
    }

    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam String reportType,
            @RequestParam(defaultValue = "excel") String format,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            Authentication authentication) {

        AnalyticsReportResponse report = analyticsService.getReport(
                reportType,
                fromDate,
                toDate,
                department,
                status,
                category,
                authentication
        );

        byte[] file;
        String filename;
        MediaType mediaType;

        if ("excel".equalsIgnoreCase(format)
                || "xlsx".equalsIgnoreCase(format)) {

            file = analyticsService.exportExcel(report);
            filename = report.reportType().toLowerCase() + "-report.xlsx";

            mediaType = MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

        } else if ("pdf".equalsIgnoreCase(format)) {

            file = analyticsService.exportPdf(report);
            filename = report.reportType().toLowerCase() + "-report.pdf";
            mediaType = MediaType.APPLICATION_PDF;

        } else {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Format must be excel, xlsx or pdf"
            );
        }

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(mediaType);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(filename)
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(file);
    }
}
