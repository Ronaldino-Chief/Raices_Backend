package com.raices.repository;

import com.raices.entity.RouteStop;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteStopRepository extends JpaRepository<RouteStop, Long> {

    List<RouteStop> findByRouteIdOrderByStopOrderAsc(Long routeId);

    List<RouteStop> findByRouteIdInOrderByRouteIdAscStopOrderAsc(Collection<Long> routeIds);
}
