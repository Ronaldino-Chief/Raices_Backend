package com.raices.repository;

import com.raices.entity.Visit;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitRepository extends JpaRepository<Visit, Long> {

    Optional<Visit> findByTouristIdAndPlaceId(Long touristId, Long placeId);

    List<Visit> findByTouristIdOrderByIdAsc(Long touristId);

    long countByTouristIdAndPlaceIdIn(Long touristId, Collection<Long> placeIds);
}
