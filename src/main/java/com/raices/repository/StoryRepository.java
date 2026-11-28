package com.raices.repository;

import com.raices.entity.Story;
import com.raices.entity.StoryStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryRepository extends JpaRepository<Story, Long> {

    List<Story> findByCommunityIdAndStatusOrderByIdAsc(Long communityId, StoryStatus status);

    List<Story> findByPlaceIdAndStatusOrderByIdAsc(Long placeId, StoryStatus status);
}
