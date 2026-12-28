package com.team4.procurement.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.team4.procurement.entity.SupplierProduct;
import com.team4.procurement.entity.Supplier;
import com.team4.procurement.repository.SupplierRepository;
import com.team4.procurement.repository.UserRepository;
import com.team4.procurement.service.SupplierProductService;

@RestController
@RequestMapping("/api/supplier-portal")
public class SupplierPortalController {
    private final SupplierProductService products;
    private final UserRepository users;
    private final SupplierRepository suppliers;
    public SupplierPortalController(SupplierProductService products, UserRepository users, SupplierRepository suppliers) {
        this.products = products; this.users = users; this.suppliers = suppliers;
    }

    @GetMapping("/profile")
    public Supplier profile(Authentication auth) {
        var user = users.findByEmail(auth.getName()).orElseThrow();
        return suppliers.findById(user.getSupplierId()).orElseThrow();
    }
    @GetMapping("/products")
    public List<SupplierProduct> products(Authentication auth) { return products.list(auth); }
    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierProduct create(@Valid @RequestBody SupplierProduct input, Authentication auth) { return products.create(input, auth); }
    @PutMapping("/products/{id}")
    public SupplierProduct update(@PathVariable Long id, @Valid @RequestBody SupplierProduct input, Authentication auth) { return products.update(id, input, auth); }
    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) { products.delete(id, auth); }
}
