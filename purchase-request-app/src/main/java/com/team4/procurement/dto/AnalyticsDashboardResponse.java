
package com.team4.procurement.dto;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsDashboardResponse(
    long totalRequests,
    long approvedRequests,
    long pendingRequests,
    long rejectedRequests,
    long totalPurchaseOrders,
    BigDecimal totalProcurementSpend,
    List<AnalyticsChartPoint> requestsByDepartment,
    List<AnalyticsChartPoint> requestsByStatus,
    List<AnalyticsChartPoint> monthlySpending,
    List<AnalyticsChartPoint> spendingByCategory,
    List<AnalyticsChartPoint> purchaseOrdersByStatus,
    List<AnalyticsChartPoint> supplierSpending
) {
}
