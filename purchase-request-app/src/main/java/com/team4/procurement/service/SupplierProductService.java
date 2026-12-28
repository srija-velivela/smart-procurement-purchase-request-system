package com.team4.procurement.service;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.entity.SupplierProduct;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.SupplierProductRepository;
import com.team4.procurement.repository.SupplierRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class SupplierProductService {
    private final SupplierProductRepository products;
    private final SupplierRepository suppliers;
    private final UserRepository users;
    public SupplierProductService(SupplierProductRepository products, SupplierRepository suppliers, UserRepository users) {
        this.products = products; this.suppliers = suppliers; this.users = users;
    }

    @Transactional(readOnly = true)
    public List<SupplierProduct> listForSupplier(Long supplierId) {
        return products.findBySupplier_SupplierIdOrderByCreatedAtDesc(supplierId);
    }

    @Transactional(readOnly = true)
    public List<SupplierProduct> list(Authentication auth) {
        User user = supplierUser(auth);
        return products.findBySupplier_SupplierIdOrderByCreatedAtDesc(user.getSupplierId());
    }

    @Transactional
    public SupplierProduct create(SupplierProduct input, Authentication auth) {
        User user = supplierUser(auth);
        String name = clean(input.getProductName());
        if (products.existsBySupplier_SupplierIdAndProductNameIgnoreCase(user.getSupplierId(), name))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have a product with this name");
        SupplierProduct product = new SupplierProduct();
        copy(input, product);
        product.setProductName(name);
        product.setSupplier(supplier(user.getSupplierId()));
        product.setActive(true);
        return products.save(product);
    }

    @Transactional
    public SupplierProduct update(Long id, SupplierProduct input, Authentication auth) {
        User user = supplierUser(auth);
        SupplierProduct product = owned(id, user.getSupplierId());
        String name = clean(input.getProductName());
        if (products.existsBySupplier_SupplierIdAndProductNameIgnoreCaseAndProductIdNot(user.getSupplierId(), name, id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have a product with this name");
        copy(input, product);
        product.setProductName(name);
        return products.save(product);
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        User user = supplierUser(auth);
        SupplierProduct product = owned(id, user.getSupplierId());
        product.setActive(false);
        products.save(product);
    }

    private SupplierProduct owned(Long id, Long supplierId) {
        return products.findByProductIdAndSupplier_SupplierId(id, supplierId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
    private Supplier supplier(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
    }
    private User supplierUser(Authentication auth) {
        User user = users.findByEmail(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus()) || !"SUPPLIER".equalsIgnoreCase(user.getRole()) || user.getSupplierId() == null)
            throw new AccessDeniedException("An active supplier account is required");
        return user;
    }
    private void copy(SupplierProduct from, SupplierProduct to) {
        if (from.getProductName() == null || from.getProductName().isBlank() || from.getCategory() == null || from.getCategory().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product name and category are required");
        if (from.getUnitPrice() == null || from.getUnitPrice().signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unit price must be greater than zero");
        if (from.getAvailableQuantity() == null || from.getAvailableQuantity() < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Available quantity cannot be negative");
        if (from.getEstimatedDeliveryDays() == null || from.getEstimatedDeliveryDays() < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estimated delivery days must be at least 1");
        to.setCategory(clean(from.getCategory()));
        to.setDescription(from.getDescription() == null ? null : from.getDescription().trim());
        to.setUnitPrice(from.getUnitPrice());
        to.setAvailableQuantity(from.getAvailableQuantity());
        to.setEstimatedDeliveryDays(from.getEstimatedDeliveryDays());
        to.setActive(from.isActive());
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
}
