package com.raices.repository;

import com.raices.entity.RouteStatus;
import com.raices.entity.TouristRoute;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TouristRouteRepository extends JpaRepository<TouristRoute, Long> {

    List<TouristRoute> findByTouristIdOrderByIdDesc(Long touristId);

    Optional<TouristRoute> findByIdAndTouristId(Long id, Long touristId);

    long countByTouristIdAndStatus(Long touristId, RouteStatus status);
}
