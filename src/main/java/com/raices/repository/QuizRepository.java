package com.raices.repository;

import com.raices.entity.Quiz;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findByPlaceIdOrderByIdAsc(Long placeId);
}
