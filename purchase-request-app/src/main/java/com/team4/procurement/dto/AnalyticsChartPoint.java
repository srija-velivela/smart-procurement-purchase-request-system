
package com.team4.procurement.dto;

import java.math.BigDecimal;

public class AnalyticsChartPoint {

    private String label;
    private BigDecimal value;

    public AnalyticsChartPoint() {
    }

    public AnalyticsChartPoint(String label, BigDecimal value) {
        this.label = label;
        this.value = value;
    }

    public AnalyticsChartPoint(String label, long value) {
        this.label = label;
        this.value = BigDecimal.valueOf(value);
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }
}
