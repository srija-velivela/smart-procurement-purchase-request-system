package com.team4.procurement.service;

import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team4.procurement.dto.SupplierPaymentRequest;
import com.team4.procurement.dto.SupplierPaymentResponse;
import com.team4.procurement.entity.*;
import com.team4.procurement.repository.*;

@Service
public class SupplierPaymentService {
    private final PurchaseOrderRepository poRepository;
    private final SupplierPaymentRepository paymentRepository;
    private final PurchaseOrderHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    public SupplierPaymentService(PurchaseOrderRepository poRepository, SupplierPaymentRepository paymentRepository,
        PurchaseOrderHistoryRepository historyRepository, UserRepository userRepository, NotificationService notificationService) {
        this.poRepository=poRepository; this.paymentRepository=paymentRepository; this.historyRepository=historyRepository;
        this.userRepository=userRepository; this.notificationService=notificationService;
    }

    @Transactional
    public SupplierPaymentResponse initiate(Long poId, SupplierPaymentRequest input, Authentication auth) {
        User actor=activeUser(auth);
        requireRole(actor,"PROCUREMENT_MANAGER");
        PurchaseOrder po=poRepository.findByIdForUpdate(poId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Purchase order not found"));
        if (!"ACKNOWLEDGED".equals(po.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Payment can be initiated only after the supplier acknowledges the purchase order");
        if (paymentRepository.findByPurchaseOrder_PurchaseOrderId(poId).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Payment has already been initiated for this purchase order");
        SupplierPayment payment=new SupplierPayment(); payment.setPurchaseOrder(po); payment.setAmount(po.getTotalAmount());
        payment.setStatus("INITIATED"); payment.setInitiatedByEmail(actor.getEmail());
        payment.setTransactionReference(clean(input == null ? null : input.transactionReference()));
        payment=paymentRepository.save(payment);
        history(po,"PAYMENT_INITIATED","Payment of ₹"+po.getTotalAmount()+" initiated. Awaiting supplier confirmation.",actor.getEmail());
        Long supplierId=po.getSupplierAssignment().getSupplier().getSupplierId();
        userRepository.findBySupplierId(supplierId).ifPresent(s->notificationService.notifyUser(s.getUserId(),"Payment confirmation required",
            "Payment for PO "+po.getPoNumber()+" has been initiated. Confirm once the funds are received.","PAYMENT","SUPPLIER_ORDERS",poId));
        notificationService.notifyAllProcurementManagers("Supplier payment initiated","Payment for PO "+po.getPoNumber()+" is awaiting supplier confirmation.","PAYMENT","PURCHASE_ORDERS",poId);
        return response(payment);
    }

    @Transactional
    public SupplierPaymentResponse confirm(Long poId, SupplierPaymentRequest input, Authentication auth) {
        User actor=activeUser(auth);
        PurchaseOrder po=poRepository.findByIdForUpdate(poId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Purchase order not found"));
        boolean owner="SUPPLIER".equals(actor.getRole()) && actor.getSupplierId()!=null && actor.getSupplierId().equals(po.getSupplierAssignment().getSupplier().getSupplierId());
        if(!owner) throw new AccessDeniedException("Only the supplier assigned to this purchase order can confirm payment");
        SupplierPayment payment=paymentRepository.findByPurchaseOrder_PurchaseOrderId(poId).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"No payment has been initiated for this purchase order"));
        if(!"INITIATED".equals(payment.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"This payment is not awaiting confirmation");
        if(!"ACKNOWLEDGED".equals(po.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"The purchase order is not awaiting payment confirmation");
        LocalDateTime now=LocalDateTime.now(); payment.setStatus("CONFIRMED"); payment.setConfirmedByEmail(actor.getEmail()); payment.setConfirmedAt(now);
        payment.setSupplierComments(clean(input==null?null:input.comments()));
        po.setStatus("PLACED"); po.setOrderPlacedAt(now); poRepository.save(po);
        history(po,"PLACED","Supplier confirmed receipt of payment. Purchase order moved to PLACED.",actor.getEmail());
        String message="Supplier confirmed payment for PO "+po.getPoNumber()+". The purchase order is now placed and ready for fulfilment.";
        notificationService.notifyAllProcurementManagers("Payment confirmed",message,"PAYMENT","PURCHASE_ORDERS",poId);
        notificationService.notifyAllAdmins("Payment confirmed",message,"PAYMENT","PURCHASE_ORDERS",poId);
        notificationService.notifyEmail(po.getPurchaseRequest().getRequesterEmail(),"Purchase order placed",message,"PURCHASE_ORDER","TRACK_REQUESTS",po.getPurchaseRequest().getRequestId());
        return response(payment);
    }

    @Transactional(readOnly=true)
    public SupplierPaymentResponse get(Long poId, Authentication auth) {
        User viewer=activeUser(auth);
        PurchaseOrder po=poRepository.findById(poId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Purchase order not found"));
        boolean allowed=switch(viewer.getRole()) {
            case "ADMIN","PROCUREMENT_MANAGER" -> true;
            case "SUPPLIER" -> viewer.getSupplierId()!=null && viewer.getSupplierId().equals(po.getSupplierAssignment().getSupplier().getSupplierId());
            case "EMPLOYEE" -> po.getPurchaseRequest().getRequesterEmail()!=null && po.getPurchaseRequest().getRequesterEmail().equalsIgnoreCase(viewer.getEmail());
            case "DEPARTMENT_MANAGER" -> viewer.getDepartment()!=null && viewer.getDepartment().equalsIgnoreCase(po.getPurchaseRequest().getDepartment());
            default -> false;
        };
        if(!allowed) throw new AccessDeniedException("You are not allowed to view this payment");
        return paymentRepository.findByPurchaseOrder_PurchaseOrderId(poId).map(this::response).orElse(null);
    }
    private SupplierPaymentResponse response(SupplierPayment p){return new SupplierPaymentResponse(p.getPaymentId(),p.getPurchaseOrder().getPurchaseOrderId(),p.getPurchaseOrder().getPoNumber(),p.getAmount(),p.getStatus(),p.getTransactionReference(),p.getInitiatedByEmail(),p.getInitiatedAt(),p.getConfirmedByEmail(),p.getConfirmedAt(),p.getSupplierComments());}
    private void history(PurchaseOrder po,String status,String comments,String email){PurchaseOrderHistory h=new PurchaseOrderHistory();h.setPurchaseOrder(po);h.setStatus(status);h.setComments(comments);h.setChangedByEmail(email);historyRepository.save(h);}
    private User activeUser(Authentication a){User u=userRepository.findByEmail(a.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User account not found"));if(!"ACTIVE".equalsIgnoreCase(u.getStatus()))throw new AccessDeniedException("Your account is not active");return u;}
    private void requireRole(User u,String role){if(!role.equals(u.getRole()))throw new AccessDeniedException("Only the Procurement Manager can initiate supplier payments");}
    private String clean(String s){return s==null||s.isBlank()?null:s.trim();}
}
