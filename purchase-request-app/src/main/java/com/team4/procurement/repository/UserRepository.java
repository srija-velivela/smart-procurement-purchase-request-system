
package com.team4.procurement.repository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.team4.procurement.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    Optional<User> findBySupplierId(Long supplierId);

    List<User> findBySupplierIdIn(Collection<Long> supplierIds);


    List<User> findByRoleAndDepartmentIgnoreCaseAndStatus(
        String role,
        String department,
        String status
    );

    List<User> findByRoleAndStatus(
        String role,
        String status
    );
}
