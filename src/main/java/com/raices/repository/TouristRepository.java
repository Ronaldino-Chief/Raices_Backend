package com.raices.repository;

import com.raices.entity.Tourist;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TouristRepository extends JpaRepository<Tourist, Long> {

    Optional<Tourist> findBySessionTokenHash(String sessionTokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Tourist t WHERE t.id = :id")
    Optional<Tourist> findByIdForUpdate(@Param("id") Long id);
}
