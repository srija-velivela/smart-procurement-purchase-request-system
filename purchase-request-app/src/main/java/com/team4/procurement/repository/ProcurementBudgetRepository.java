package com.team4.procurement.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.team4.procurement.entity.ProcurementBudget;

public interface ProcurementBudgetRepository extends JpaRepository<ProcurementBudget, Long> {
    // Native SQL avoids Hibernate generating MySQL-incompatible `FOR UPDATE OF alias` syntax on TiDB.
    @Query(value = "SELECT * FROM procurement_budget WHERE budget_id = :budgetId FOR UPDATE", nativeQuery = true)
    Optional<ProcurementBudget> lockByBudgetId(@Param("budgetId") Long budgetId);
}
