
package com.team4.procurement.service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.security.core.Authentication;

import com.team4.procurement.entity.User;
import com.team4.procurement.repository.UserRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.team4.procurement.dto.AnalyticsChartPoint;
import com.team4.procurement.dto.AnalyticsDashboardResponse;
import com.team4.procurement.dto.AnalyticsReportResponse;

import com.team4.procurement.entity.PurchaseOrder;
import com.team4.procurement.entity.PurchaseRequest;
import com.team4.procurement.entity.Supplier;

import com.team4.procurement.repository.PurchaseOrderRepository;
import com.team4.procurement.repository.PurchaseRequestRepository;
import com.team4.procurement.repository.SupplierRepository;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.util.CellRangeAddress;
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final PurchaseRequestRepository requestRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
        PurchaseRequestRepository requestRepository,
        PurchaseOrderRepository purchaseOrderRepository,
        SupplierRepository supplierRepository,
        UserRepository userRepository) {

        this.requestRepository = requestRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // DASHBOARD
    // --------------------------------------------------

    public AnalyticsDashboardResponse getDashboard(Authentication authentication) {

        User user = getAnalyticsUser(authentication);
        String departmentScope = "DEPARTMENT_MANAGER".equals(user.getRole())
                ? user.getDepartment()
                : null;

        List<PurchaseRequest> requests = requestRepository.findAll().stream()
                .filter(r -> departmentScope == null
                        || matches(r.getDepartment(), departmentScope))
                .toList();

        List<PurchaseOrder> orders = purchaseOrderRepository.findAll().stream()
                .filter(order -> {
                    if (departmentScope == null) {
                        return true;
                    }

                    PurchaseRequest request = order.getPurchaseRequest();

                    return request != null
                            && matches(request.getDepartment(), departmentScope);
                })
                .toList();

        long total = requests.size();

        long approved = requests.stream()
                .filter(r -> equalsIgnoreCase(r.getStatus(), "APPROVED"))
                .count();

        long pending = requests.stream()
                .filter(r -> equalsIgnoreCase(r.getStatus(), "PENDING"))
                .count();

        long rejected = requests.stream()
                .filter(r -> equalsIgnoreCase(r.getStatus(), "REJECTED"))
                .count();

        BigDecimal totalSpend = orders.stream()
                .map(PurchaseOrder::getTotalAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> departmentCounts = new TreeMap<>();
        Map<String, BigDecimal> statusCounts = new TreeMap<>();
        Map<String, BigDecimal> monthlySpend = new TreeMap<>();
        Map<String, BigDecimal> categorySpend = new TreeMap<>();
        Map<String, BigDecimal> poStatusCounts = new TreeMap<>();
        Map<String, BigDecimal> supplierSpend = new TreeMap<>();

        for (PurchaseRequest request : requests) {

            addValue(
                    departmentCounts,
                    safeLabel(request.getDepartment()),
                    BigDecimal.ONE
            );

            addValue(
                    statusCounts,
                    safeLabel(request.getStatus()),
                    BigDecimal.ONE
            );
        }

        for (PurchaseOrder order : orders) {

            BigDecimal amount = order.getTotalAmount() == null
                    ? BigDecimal.ZERO
                    : order.getTotalAmount();

            addValue(
                    poStatusCounts,
                    safeLabel(order.getStatus()),
                    BigDecimal.ONE
            );

            PurchaseRequest request = order.getPurchaseRequest();

            if (request != null) {
                addValue(
                        categorySpend,
                        safeLabel(request.getCategory()),
                        amount
                );
            }

            if (order.getCreatedAt() != null) {
                String month = order.getCreatedAt()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM"));

                addValue(monthlySpend, month, amount);
            }

            if (order.getSupplierAssignment() != null
                    && order.getSupplierAssignment().getSupplier() != null) {

                String supplierName = safeLabel(
                        order.getSupplierAssignment()
                                .getSupplier()
                                .getSupplierName()
                );

                addValue(supplierSpend, supplierName, amount);
            }
        }

        return new AnalyticsDashboardResponse(
                total,
                approved,
                pending,
                rejected,
                orders.size(),
                totalSpend,
                toPoints(departmentCounts),
                toPoints(statusCounts),
                toPoints(monthlySpend),
                toPoints(categorySpend),
                toPoints(poStatusCounts),
                toPoints(supplierSpend)
        );
    }

    // --------------------------------------------------
    // REPORT DATA
    // --------------------------------------------------

    public AnalyticsReportResponse getReport(
            String reportType,
            LocalDate fromDate,
            LocalDate toDate,
            String department,
            String status,
            String category,
            Authentication authentication) {
        User user = getAnalyticsUser(authentication);

        String role = user.getRole();
        String scopedDepartment = department;

        if ("DEPARTMENT_MANAGER".equals(role)) {

            if (department != null
                    && !department.isBlank()
                    && !department.equalsIgnoreCase(user.getDepartment())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You can only view analytics for your own department"
                );
            }

            scopedDepartment = user.getDepartment();
        }
        if (reportType == null || reportType.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Report type is required"
            );
        }

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "From date cannot be after to date"
            );
        }

        String type = reportType.trim().toUpperCase(Locale.ROOT);

        List<String> columns = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();
        if ("DEPARTMENT_MANAGER".equals(role) && "SUPPLIERS".equals(type)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Department Managers cannot access supplier reports"
            );
        }
        switch (type) {

            case "PURCHASE_REQUESTS" -> {

                columns = List.of(
                    "Request ID",
                    "Requester",
                    "Department",
                    "Item",
                    "Category",
                    "Quantity",
                    "Estimated Price",
                    "Status",
                    "Approval Stage",
                    "Created At"
                );

                for (PurchaseRequest request : filteredRequests(fromDate, toDate, scopedDepartment, status, category)) {

                    rows.add(List.of(
                        value(request.getRequestId()),
                        value(request.getRequesterName()),
                        value(request.getDepartment()),
                        value(request.getItemName()),
                        value(request.getCategory()),
                        value(request.getQuantity()),
                        value(request.getEstimatedPrice()),
                        value(request.getStatus()),
                        value(request.getApprovalStage()),
                        value(request.getCreatedAt())
                    ));
                }
            }

            case "PURCHASE_ORDERS" -> {

                columns = List.of(
                    "PO Number",
                    "Request ID",
                    "Item",
                    "Department",
                    "Supplier",
                    "Total Amount",
                    "Expected Delivery",
                    "PO Status",
                    "Created At"
                );

                for (PurchaseOrder order : filteredOrders(fromDate, toDate, scopedDepartment, status, category)) {

                    PurchaseRequest request = order.getPurchaseRequest();

                    String supplierName = "";

                    if (order.getSupplierAssignment() != null
                            && order.getSupplierAssignment().getSupplier() != null) {

                        supplierName = value(
                            order.getSupplierAssignment()
                                .getSupplier()
                                .getSupplierName()
                        );
                    }

                    rows.add(List.of(
                        value(order.getPoNumber()),
                        request == null ? "" : value(request.getRequestId()),
                        request == null ? "" : value(request.getItemName()),
                        request == null ? "" : value(request.getDepartment()),
                        supplierName,
                        value(order.getTotalAmount()),
                        value(order.getExpectedDeliveryDate()),
                        value(order.getStatus()),
                        value(order.getCreatedAt())
                    ));
                }
            }

            case "SUPPLIERS" -> {

                columns = List.of(
                    "Supplier ID",
                    "Supplier Name",
                    "Contact Person",
                    "Email",
                    "Phone",
                    "Category",
                    "Status",
                    "Created At"
                );

                for (Supplier supplier : filteredSuppliers(
                        fromDate, toDate, status, category)) {

                    rows.add(List.of(
                        value(supplier.getSupplierId()),
                        value(supplier.getSupplierName()),
                        value(supplier.getContactPerson()),
                        value(supplier.getEmail()),
                        value(supplier.getPhone()),
                        value(supplier.getCategory()),
                        value(supplier.getStatus()),
                        value(supplier.getCreatedAt())
                    ));
                }
            }

            case "DEPARTMENT_SPENDING" -> {

                columns = List.of(
                    "Department",
                    "Purchase Order Count",
                    "Total Spending"
                );

                Map<String, BigDecimal> spending = new TreeMap<>();
                Map<String, Long> counts = new TreeMap<>();

                for (PurchaseOrder order : filteredOrders(
                        fromDate, toDate, department, status, category)) {

                    PurchaseRequest request = order.getPurchaseRequest();

                    String name = request == null
                        ? "Unassigned"
                        : safeLabel(request.getDepartment());

                    BigDecimal amount = order.getTotalAmount() == null
                        ? BigDecimal.ZERO
                        : order.getTotalAmount();

                    addValue(spending, name, amount);
                    counts.merge(name, 1L, Long::sum);
                }

                for (String name : spending.keySet()) {

                    rows.add(List.of(
                        name,
                        value(counts.get(name)),
                        value(spending.get(name))
                    ));
                }
            }

            case "MONTHLY_SPENDING" -> {

                columns = List.of(
                    "Month",
                    "Purchase Order Count",
                    "Total Spending"
                );

                Map<String, BigDecimal> spending = new TreeMap<>();
                Map<String, Long> counts = new TreeMap<>();

                for (PurchaseOrder order : filteredOrders(
                        fromDate, toDate, department, status, category)) {

                    if (order.getCreatedAt() == null) {
                        continue;
                    }

                    String month = order.getCreatedAt()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM"));

                    BigDecimal amount = order.getTotalAmount() == null
                        ? BigDecimal.ZERO
                        : order.getTotalAmount();

                    addValue(spending, month, amount);
                    counts.merge(month, 1L, Long::sum);
                }

                for (String month : spending.keySet()) {

                    rows.add(List.of(
                        month,
                        value(counts.get(month)),
                        value(spending.get(month))
                    ));
                }
            }

            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported report type. Use PURCHASE_REQUESTS, PURCHASE_ORDERS, SUPPLIERS, DEPARTMENT_SPENDING or MONTHLY_SPENDING."
            );
        }

        return new AnalyticsReportResponse(
            type,
            LocalDateTime.now(),
            columns,
            rows
        );
    }

    // --------------------------------------------------
    // FILTERING
    // --------------------------------------------------

    private List<PurchaseRequest> filteredRequests(
            LocalDate fromDate,
            LocalDate toDate,
            String department,
            String status,
            String category) {

        return requestRepository.findAll().stream()
            .filter(r -> withinDates(r.getCreatedAt(), fromDate, toDate))
            .filter(r -> matches(r.getDepartment(), department))
            .filter(r -> matches(r.getStatus(), status))
            .filter(r -> matches(r.getCategory(), category))
            .toList();
    }

    private List<PurchaseOrder> filteredOrders(
            LocalDate fromDate,
            LocalDate toDate,
            String department,
            String status,
            String category) {

        return purchaseOrderRepository.findAll().stream()
            .filter(po -> withinDates(po.getCreatedAt(), fromDate, toDate))
            .filter(po -> {
                PurchaseRequest request = po.getPurchaseRequest();

                if (department != null && !department.isBlank()) {
                    if (request == null
                            || !matches(request.getDepartment(), department)) {
                        return false;
                    }
                }

                return request == null
                        || (matches(request.getStatus(), status)
                            && matches(request.getCategory(), category));
            })
            .toList();
    }

    private List<Supplier> filteredSuppliers(
            LocalDate fromDate,
            LocalDate toDate,
            String status,
            String category) {

        return supplierRepository.findAll().stream()
            .filter(s -> withinDates(s.getCreatedAt(), fromDate, toDate))
            .filter(s -> matches(s.getStatus(), status))
            .filter(s -> matches(s.getCategory(), category))
            .toList();
    }

    private boolean withinDates(
            LocalDateTime dateTime,
            LocalDate fromDate,
            LocalDate toDate) {

        if (dateTime == null) {
            return fromDate == null && toDate == null;
        }

        if (fromDate != null && dateTime.isBefore(fromDate.atStartOfDay())) {
            return false;
        }

        if (toDate != null
                && dateTime.isAfter(toDate.atTime(23, 59, 59, 999999999))) {
            return false;
        }

        return true;
    }

    private boolean matches(String actual, String filter) {

        return filter == null
            || filter.isBlank()
            || (actual != null && actual.equalsIgnoreCase(filter.trim()));
    }

    // --------------------------------------------------
    // EXCEL EXPORT
    // --------------------------------------------------

    public byte[] exportExcel(AnalyticsReportResponse report) {

        try (
            Workbook workbook = new XSSFWorkbook();
            ByteArrayOutputStream output = new ByteArrayOutputStream()
        ) {

            Sheet sheet = workbook.createSheet("Analytics Report");

            // Title style
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleFont.setColor(IndexedColors.WHITE.getIndex());

            titleStyle.setFont(titleFont);
            titleStyle.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(
                org.apache.poi.ss.usermodel.VerticalAlignment.CENTER
            );

            // Metadata style
            CellStyle infoStyle = workbook.createCellStyle();
            Font infoFont = workbook.createFont();
            infoFont.setItalic(true);
            infoFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            infoStyle.setFont(infoFont);

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.TEAL.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(
                org.apache.poi.ss.usermodel.VerticalAlignment.CENTER
            );
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            // Data style
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            dataStyle.setVerticalAlignment(
                org.apache.poi.ss.usermodel.VerticalAlignment.CENTER
            );

            // Alternate row style
            CellStyle alternateStyle = workbook.createCellStyle();
            alternateStyle.cloneStyleFrom(dataStyle);
            alternateStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            alternateStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Currency style
            DataFormat format = workbook.createDataFormat();

            CellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.cloneStyleFrom(dataStyle);
            currencyStyle.setDataFormat(format.getFormat("₹#,##0.00"));

            CellStyle alternateCurrencyStyle = workbook.createCellStyle();
            alternateCurrencyStyle.cloneStyleFrom(alternateStyle);
            alternateCurrencyStyle.setDataFormat(format.getFormat("₹#,##0.00"));

            // Report title
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(32);

            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("PROCUREMENT ANALYTICS REPORT");
            titleCell.setCellStyle(titleStyle);

            if (!report.columns().isEmpty()) {
                sheet.addMergedRegion(
                    new CellRangeAddress(
                        0, 0, 0, report.columns().size() - 1
                    )
                );
            }

            // Report information
            Row typeRow = sheet.createRow(1);
            typeRow.createCell(0).setCellValue(
                "Report Type: " + report.reportType().replace("_", " ")
            );
            typeRow.getCell(0).setCellStyle(infoStyle);

            Row dateRow = sheet.createRow(2);
            dateRow.createCell(0).setCellValue(
                "Generated: " + report.generatedAt()
            );
            dateRow.getCell(0).setCellStyle(infoStyle);

            // Column headings
            Row headerRow = sheet.createRow(4);
            headerRow.setHeightInPoints(25);

            for (int i = 0; i < report.columns().size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(report.columns().get(i));
                cell.setCellStyle(headerStyle);
            }

            // Report data
            int rowIndex = 5;

            for (int r = 0; r < report.rows().size(); r++) {

                List<String> data = report.rows().get(r);
                Row row = sheet.createRow(rowIndex++);

                for (int c = 0; c < report.columns().size(); c++) {

                    String value = c < data.size() ? data.get(c) : "";
                    Cell cell = row.createCell(c);

                    String columnName = report.columns().get(c)
                        .toLowerCase(Locale.ROOT);

                    boolean currencyColumn =
                        columnName.contains("price")
                        || columnName.contains("amount")
                        || columnName.contains("spending");

                    // Store monetary values as numbers for Excel calculations.
                    if (currencyColumn && value != null && !value.isBlank()) {
                        try {
                            cell.setCellValue(new BigDecimal(value).doubleValue());
                            cell.setCellStyle(
                                r % 2 == 0
                                    ? currencyStyle
                                    : alternateCurrencyStyle
                            );
                        } catch (NumberFormatException ex) {
                            cell.setCellValue(value);
                            cell.setCellStyle(
                                r % 2 == 0 ? dataStyle : alternateStyle
                            );
                        }
                    } else {
                        cell.setCellValue(value == null ? "" : value);
                        cell.setCellStyle(
                            r % 2 == 0 ? dataStyle : alternateStyle
                        );
                    }
                }
            }

            // Column sizing
            for (int i = 0; i < report.columns().size(); i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(
                    i,
                    Math.min(sheet.getColumnWidth(i) + 800, 14000)
                );
            }

            // Filter and freeze headings
            if (!report.rows().isEmpty() && !report.columns().isEmpty()) {
                sheet.setAutoFilter(
                    new CellRangeAddress(
                        4,
                        4 + report.rows().size(),
                        0,
                        report.columns().size() - 1
                    )
                );
            }

            sheet.createFreezePane(0, 5);

            // Print settings
            sheet.setFitToPage(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);
            sheet.getPrintSetup().setLandscape(true);

            workbook.write(output);
            return output.toByteArray();

        } catch (Exception ex) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to generate Excel report",
                ex
            );
        }
    }

    // --------------------------------------------------
    // PDF EXPORT
    // --------------------------------------------------
    public byte[] exportPdf(AnalyticsReportResponse report) {

        try (
            PDDocument document = new PDDocument();
            ByteArrayOutputStream output = new ByteArrayOutputStream()
        ) {

            final float margin = 30;
            final float pageWidth = PDRectangle.A4.getHeight();
            final float pageHeight = PDRectangle.A4.getWidth();
            final float tableWidth = pageWidth - (margin * 2);

            List<String> columns = report.columns();

            if (columns.isEmpty()) {
                throw new IllegalArgumentException(
                    "The report has no columns"
                );
            }

            // Calculate readable column widths.
            float[] columnWidths = new float[columns.size()];
            float totalWeight = 0;

            for (int i = 0; i < columns.size(); i++) {

                int maxLength = columns.get(i).length();

                for (List<String> row : report.rows()) {
                    if (i < row.size() && row.get(i) != null) {
                        maxLength = Math.max(
                            maxLength,
                            Math.min(row.get(i).length(), 35)
                        );
                    }
                }

                columnWidths[i] = Math.max(9, Math.min(maxLength, 30));
                totalWeight += columnWidths[i];
            }

            for (int i = 0; i < columnWidths.length; i++) {
                columnWidths[i] =
                    (columnWidths[i] / totalWeight) * tableWidth;
            }

            PDPage page = new PDPage(
                new PDRectangle(
                    PDRectangle.A4.getHeight(),
                    PDRectangle.A4.getWidth()
                )
            );

            document.addPage(page);

            PDPageContentStream content =
                new PDPageContentStream(document, page);

            float y = pageHeight - margin;

            // Main title
            content.beginText();
            content.setFont(PDType1Font.HELVETICA_BOLD, 17);
            content.setNonStrokingColor(15, 76, 76);
            content.newLineAtOffset(margin, y);
            content.showText("PROCUREMENT ANALYTICS REPORT");
            content.endText();

            y -= 25;

            // Report type
            drawPdfText(
                content,
                "Report Type: " + report.reportType().replace("_", " "),
                margin,
                y,
                9,
                false
            );

            y -= 15;

            // Generated date
            drawPdfText(
                content,
                "Generated: " + report.generatedAt(),
                margin,
                y,
                8,
                false
            );

            y -= 25;

            // Draw table header
            y = drawPdfTableHeader(
                content,
                columns,
                columnWidths,
                margin,
                y
            );

            // Draw data rows
            for (List<String> row : report.rows()) {

                List<List<String>> wrappedCells = new ArrayList<>();
                int maxLines = 1;

                for (int i = 0; i < columns.size(); i++) {

                    String value = i < row.size() && row.get(i) != null
                        ? pdfSafe(row.get(i))
                        : "";

                    List<String> wrapped = wrapPdfText(
                        value,
                        Math.max(1, (int) (columnWidths[i] / 4.0))
                    );

                    wrappedCells.add(wrapped);
                    maxLines = Math.max(maxLines, wrapped.size());
                }

                float rowHeight = Math.max(24, maxLines * 11 + 10);

                // Start a new page if this row does not fit.
                if (y - rowHeight < margin) {

                    content.close();

                    page = new PDPage(
                        new PDRectangle(
                            PDRectangle.A4.getHeight(),
                            PDRectangle.A4.getWidth()
                        )
                    );

                    document.addPage(page);

                    content = new PDPageContentStream(document, page);
                    y = pageHeight - margin;

                    y = drawPdfTableHeader(
                        content,
                        columns,
                        columnWidths,
                        margin,
                        y
                    );
                }

                float x = margin;

                // Alternate row background
                if (report.rows().indexOf(row) % 2 == 1) {
                    content.setNonStrokingColor(240, 247, 247);
                    content.addRect(
                        margin,
                        y - rowHeight,
                        tableWidth,
                        rowHeight
                    );
                    content.fill();
                }

                for (int i = 0; i < columns.size(); i++) {

                    // Cell borders
                    content.setStrokingColor(210, 220, 220);
                    content.addRect(
                        x,
                        y - rowHeight,
                        columnWidths[i],
                        rowHeight
                    );
                    content.stroke();

                    float textY = y - 14;

                    for (String line : wrappedCells.get(i)) {
                        drawPdfText(
                            content,
                            line,
                            x + 4,
                            textY,
                            7,
                            false
                        );
                        textY -= 11;
                    }

                    x += columnWidths[i];
                }

                y -= rowHeight;
            }

            content.close();

            document.save(output);
            return output.toByteArray();

        } catch (Exception ex) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to generate PDF report",
                ex
            );
        }
    }
    private float drawPdfTableHeader(
        PDPageContentStream content,
        List<String> columns,
        float[] widths,
        float startX,
        float y) throws Exception {

        float height = 28;
        float x = startX;

        for (int i = 0; i < columns.size(); i++) {

            content.setNonStrokingColor(15, 100, 95);
            content.addRect(
                x,
                y - height,
                widths[i],
                height
            );
            content.fill();

            content.setStrokingColor(255, 255, 255);
            content.addRect(
                x,
                y - height,
                widths[i],
                height
            );
            content.stroke();

            drawPdfText(
                content,
                pdfSafe(columns.get(i)),
                x + 4,
                y - 17,
                7,
                true
            );

            x += widths[i];
        }

        return y - height;
    }


    private void drawPdfText(
            PDPageContentStream content,
            String text,
            float x,
            float y,
            float fontSize,
            boolean bold) throws Exception {

        content.beginText();

        content.setFont(
            bold ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA,
            fontSize
        );

        content.setNonStrokingColor(
            bold ? 255 : 35,
            bold ? 255 : 45,
            bold ? 255 : 45
        );

        content.newLineAtOffset(x, y);
        content.showText(pdfSafe(text));
        content.endText();
    }


    private List<String> wrapPdfText(String text, int maxCharacters) {

        List<String> lines = new ArrayList<>();

        if (text == null || text.isBlank()) {
            lines.add("");
            return lines;
        }

        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String word : words) {

            while (word.length() > maxCharacters) {

                if (!current.isEmpty()) {
                    lines.add(current.toString());
                    current.setLength(0);
                }

                lines.add(word.substring(0, maxCharacters));
                word = word.substring(maxCharacters);
            }

            if (current.length() + word.length() + 1 > maxCharacters) {
                lines.add(current.toString());
                current.setLength(0);
            }

            if (!current.isEmpty()) {
                current.append(" ");
            }

            current.append(word);
        }

        if (!current.isEmpty()) {
            lines.add(current.toString());
        }

        return lines;
    }


    private String pdfSafe(String value) {

        if (value == null) {
            return "";
        }

        return value
            .replace("₹", "Rs.")
            .replace("–", "-")
            .replace("—", "-")
            .replace("’", "'")
            .replace("“", "\"")
            .replace("”", "\"")
            .replaceAll("[^\\x20-\\x7E]", "?");
    }
    // --------------------------------------------------
    // HELPERS
    // --------------------------------------------------

    private void addValue(
            Map<String, BigDecimal> map,
            String label,
            BigDecimal amount) {

        map.merge(label, amount, BigDecimal::add);
    }

    private List<AnalyticsChartPoint> toPoints(
            Map<String, BigDecimal> values) {

        return values.entrySet().stream()
            .map(entry -> new AnalyticsChartPoint(
                entry.getKey(),
                entry.getValue()
            ))
            .toList();
    }

    private String safeLabel(String value) {
        return value == null || value.isBlank() ? "Unknown" : value;
    }

    private String value(Object object) {
        return object == null ? "" : object.toString();
    }

    private boolean equalsIgnoreCase(String first, String second) {
        return first != null && second != null
            && first.equalsIgnoreCase(second);
    }
    private User getAnalyticsUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Inactive users cannot access analytics"
            );
        }

        String role = user.getRole();

        if (!"ADMIN".equals(role)
                && !"PROCUREMENT_MANAGER".equals(role)
                && !"DEPARTMENT_MANAGER".equals(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorised to access analytics"
            );
        }

        if ("DEPARTMENT_MANAGER".equals(role)
                && (user.getDepartment() == null
                    || user.getDepartment().isBlank())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account does not have a department assigned"
            );
        }

        return user;
    }
}
