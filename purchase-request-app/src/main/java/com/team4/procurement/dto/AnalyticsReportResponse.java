
package com.team4.procurement.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AnalyticsReportResponse(
    String reportType,
    LocalDateTime generatedAt,
    List<String> columns,
    List<List<String>> rows
) {
}
