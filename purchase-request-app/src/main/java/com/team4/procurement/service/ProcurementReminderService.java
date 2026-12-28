package com.team4.procurement.service;

import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.team4.procurement.entity.*;
import com.team4.procurement.repository.*;

@Service
public class ProcurementReminderService {
    private static final int DAYS=7;
    private final PurchaseRequestRepository requestRepository;
    private final PurchaseOrderRepository poRepository;
    private final SupplierPaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    public ProcurementReminderService(PurchaseRequestRepository requestRepository,PurchaseOrderRepository poRepository,
        SupplierPaymentRepository paymentRepository,UserRepository userRepository,NotificationService notificationService){
        this.requestRepository=requestRepository;this.poRepository=poRepository;this.paymentRepository=paymentRepository;
        this.userRepository=userRepository;this.notificationService=notificationService;
    }
    @Scheduled(cron="0 0 9 * * *", zone="Asia/Kolkata")
    @Transactional
    public void sendOverdueReminders(){
        LocalDateTime now=LocalDateTime.now();
        for(PurchaseRequest r:requestRepository.findAll()){
            if(!"PENDING".equalsIgnoreCase(r.getStatus()) && !"REVIEW_REQUIRED".equalsIgnoreCase(r.getSourcingStatus()) && !"BUDGET_REVIEW_REQUIRED".equalsIgnoreCase(r.getSourcingStatus()))continue;
            String stage=("REVIEW_REQUIRED".equalsIgnoreCase(r.getSourcingStatus()) || "BUDGET_REVIEW_REQUIRED".equalsIgnoreCase(r.getSourcingStatus()))?"SOURCING_REVIEW":r.getApprovalStage();
            LocalDateTime anchor=r.getUpdatedAt()==null?r.getCreatedAt():r.getUpdatedAt();
            if(anchor==null || anchor.isAfter(now.minusDays(DAYS)) || !due(r.getLastReminderStage(),r.getLastReminderAt(),stage,now))continue;
            String pr=String.format(Locale.ROOT,"PR-%04d",r.getRequestNumber()==null?r.getRequestId():r.getRequestNumber());
            if("DEPARTMENT_MANAGER".equals(stage))notificationService.notifyDepartmentManagers(r.getDepartment(),"Purchase request awaiting approval",pr+" has been awaiting department approval for at least 7 days.","REMINDER","DEPARTMENT_REQUESTS",r.getRequestId());
            else notificationService.notifyAllProcurementManagers("Purchase request requires action",pr+" has been awaiting procurement action for at least 7 days.","REMINDER","PURCHASE_REQUESTS",r.getRequestId());
            r.setLastReminderAt(now);r.setLastReminderStage(stage);
        }
        for(PurchaseOrder po:poRepository.findAll()){
            String status=po.getStatus();String stage;LocalDateTime anchor;String title;String message;
            switch(status){
                case "GENERATED" -> {stage="SUPPLIER_ACKNOWLEDGEMENT";anchor=po.getCreatedAt();title="Purchase order awaiting supplier response";message="PO "+po.getPoNumber()+" has been waiting for your acknowledgement for at least 7 days.";}
                case "ACKNOWLEDGED" -> {
                    var payment=paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).orElse(null);
                    if(payment!=null && "INITIATED".equals(payment.getStatus())){stage="SUPPLIER_PAYMENT_CONFIRMATION";anchor=payment.getInitiatedAt();title="Payment confirmation pending";message="Please confirm receipt of payment for PO "+po.getPoNumber()+".";}
                    else {stage="PROCUREMENT_PAYMENT_ACTION";anchor=po.getAcknowledgedAt();title="Payment initiation pending";message="PO "+po.getPoNumber()+" has been acknowledged by the supplier and is waiting for payment initiation.";}
                }
                case "PLACED" -> {stage="SUPPLIER_SHIPMENT";anchor=po.getOrderPlacedAt();title="Shipment update overdue";message="PO "+po.getPoNumber()+" is awaiting shipment progress.";}
                case "SHIPPED" -> {stage="SUPPLIER_DELIVERY_REPORT";anchor=po.getShippedAt();title="Delivery report overdue";message="PO "+po.getPoNumber()+" is awaiting the supplier's delivery report.";}
                case "DELIVERY_REPORTED" -> {stage="EMPLOYEE_RECEIPT_CONFIRMATION";anchor=po.getDeliveryReportedAt();title="Delivery confirmation pending";message="Please verify the goods and confirm receipt for PO "+po.getPoNumber()+".";}
                case "DELIVERED" -> {stage="PROCUREMENT_COMPLETION";anchor=po.getDeliveredAt();title="Purchase order completion pending";message="PO "+po.getPoNumber()+" is awaiting final completion by Procurement.";}
                default -> {continue;}
            }
            if(anchor==null || anchor.isAfter(now.minusDays(DAYS)) || !due(po.getLastReminderStage(),po.getLastReminderAt(),stage,now))continue;
            if(stage.startsWith("SUPPLIER_"))userRepository.findBySupplierId(po.getSupplierAssignment().getSupplier().getSupplierId()).ifPresent(u->notificationService.notifyUser(u.getUserId(),title,message,"REMINDER","SUPPLIER_ORDERS",po.getPurchaseOrderId()));
            else if(stage.startsWith("EMPLOYEE_"))notificationService.notifyEmail(po.getPurchaseRequest().getRequesterEmail(),title,message,"REMINDER","TRACK_REQUESTS",po.getPurchaseRequest().getRequestId());
            else notificationService.notifyAllProcurementManagers(title,message,"REMINDER","PURCHASE_ORDERS",po.getPurchaseOrderId());
            po.setLastReminderAt(now);po.setLastReminderStage(stage);
        }
    }
    private boolean due(String previousStage,LocalDateTime last,String stage,LocalDateTime now){return !stage.equals(previousStage)||last==null||last.isBefore(now.minusDays(DAYS));}
}
