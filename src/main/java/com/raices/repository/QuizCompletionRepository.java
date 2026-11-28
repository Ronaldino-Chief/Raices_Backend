package com.raices.repository;

import com.raices.entity.QuizCompletion;
import com.raices.entity.QuizCompletionId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizCompletionRepository extends JpaRepository<QuizCompletion, QuizCompletionId> {
}
