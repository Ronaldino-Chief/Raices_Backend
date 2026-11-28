package com.raices.repository;

import com.raices.entity.BusinessRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessRequestRepository extends JpaRepository<BusinessRequest, Long> {
}
