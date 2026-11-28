package com.raices.repository;

import com.raices.entity.Place;
import com.raices.entity.PlaceStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    List<Place> findByCommunityIdAndStatusOrderByIdAsc(Long communityId, PlaceStatus status);

    List<Place> findByCommunityIdAndStatusAndIsDemoFalseOrderByIdAsc(Long communityId, PlaceStatus status);

    Optional<Place> findByIdAndStatus(Long id, PlaceStatus status);

    Optional<Place> findByIdAndStatusAndIsDemoFalse(Long id, PlaceStatus status);

    List<Place> findAllByIdInAndStatus(Collection<Long> ids, PlaceStatus status);
}
