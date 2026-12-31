package com.team4.procurement.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team4.procurement.dto.*;
import com.team4.procurement.entity.*;
import com.team4.procurement.repository.*;

@Service
public class ProcurementBudgetService {
    private final ProcurementBudgetRepository budgetRepository;
    private final PurchaseOrderRepository poRepository;
    private final SupplierPaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    public ProcurementBudgetService(ProcurementBudgetRepository budgetRepository, PurchaseOrderRepository poRepository,
        SupplierPaymentRepository paymentRepository, UserRepository userRepository, NotificationService notificationService){
        this.budgetRepository=budgetRepository;this.poRepository=poRepository;this.paymentRepository=paymentRepository;
        this.userRepository=userRepository;this.notificationService=notificationService;
    }
    @Transactional(readOnly=true)
    public ProcurementBudgetResponse getSummary(Authentication auth){User u=activeUser(auth);requireViewer(u);return summary(budgetRepository.findById(1L).orElse(null));}
    @Transactional
    public ProcurementBudgetResponse update(ProcurementBudgetRequest input, Authentication auth){
        User u=activeUser(auth);if(!"ADMIN".equals(u.getRole()))throw new AccessDeniedException("Only Admin can configure the procurement budget");
        ProcurementBudget b=budgetRepository.lockByBudgetId(1L).orElseGet(()->{ProcurementBudget x=new ProcurementBudget();x.setBudgetId(1L);return x;});
        BigDecimal committed=committedAmount();
        if(input.totalBudget().compareTo(committed)<0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Budget cannot be lower than the amount already spent or reserved (₹"+committed+")");
        b.setTotalBudget(input.totalBudget());b.setUpdatedByEmail(u.getEmail());budgetRepository.save(b);
        notificationService.notifyAllProcurementManagers("Procurement budget updated","The available procurement budget has been updated by Admin.","BUDGET","DASHBOARD",1L);
        return summary(b);
    }
    @Transactional
    public boolean canReserve(BigDecimal amount){
        ProcurementBudget b=budgetRepository.lockByBudgetId(1L).orElse(null);
        if(b==null || b.getTotalBudget()==null)return false;
        BigDecimal committed=committedAmount();
        return b.getTotalBudget().subtract(committed).compareTo(amount)>=0;
    }
    @Transactional(readOnly=true)
    public ProcurementBudgetResponse currentSummary(){return summary(budgetRepository.findById(1L).orElse(null));}
    private ProcurementBudgetResponse summary(ProcurementBudget b){
        BigDecimal spent=paymentRepository.findAll().stream().filter(p->"CONFIRMED".equals(p.getStatus())).map(SupplierPayment::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal reserved=poRepository.findAll().stream().filter(po->!"REJECTED".equals(po.getStatus()))
            .filter(po->paymentRepository.findByPurchaseOrder_PurchaseOrderId(po.getPurchaseOrderId()).map(p->!"CONFIRMED".equals(p.getStatus())).orElse(true))
            .map(PurchaseOrder::getTotalAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal total=b==null||b.getTotalBudget()==null?BigDecimal.ZERO:b.getTotalBudget();
        BigDecimal remaining=b==null?BigDecimal.ZERO:total.subtract(spent).subtract(reserved);
        return new ProcurementBudgetResponse(b!=null,total,spent,reserved,remaining,b==null?null:b.getUpdatedByEmail(),b==null?null:b.getUpdatedAt());
    }
    private BigDecimal committedAmount(){ProcurementBudget b=budgetRepository.findById(1L).orElse(null);ProcurementBudgetResponse s=summary(b);return s.spentAmount().add(s.reservedAmount());}
    private User activeUser(Authentication a){User u=userRepository.findByEmail(a.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User account not found"));if(!"ACTIVE".equalsIgnoreCase(u.getStatus()))throw new AccessDeniedException("Your account is not active");return u;}
    private void requireViewer(User u){if(!List.of("ADMIN","PROCUREMENT_MANAGER").contains(u.getRole()))throw new AccessDeniedException("You are not allowed to view procurement budget details");}
}
