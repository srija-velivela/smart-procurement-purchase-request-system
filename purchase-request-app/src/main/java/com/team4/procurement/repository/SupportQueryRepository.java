
package com.team4.procurement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.team4.procurement.entity.SupportQuery;

public interface SupportQueryRepository
        extends JpaRepository<SupportQuery, Long> {

    List<SupportQuery> findByUser_UserIdOrderByCreatedAtDesc(Long userId);

    List<SupportQuery> findAllByOrderByCreatedAtDesc();
}
