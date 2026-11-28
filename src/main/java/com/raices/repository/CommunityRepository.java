package com.raices.repository;

import com.raices.entity.Community;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunityRepository extends JpaRepository<Community, Long> {

    List<Community> findAllByOrderByIdAsc();
}
