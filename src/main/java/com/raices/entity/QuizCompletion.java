package com.raices.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "quiz_completions")
public class QuizCompletion {

    @EmbeddedId
    private QuizCompletionId id;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt = Instant.now();

    public QuizCompletion() {
    }

    public QuizCompletion(Long touristId, Long quizId) {
        this.id = new QuizCompletionId(touristId, quizId);
        this.completedAt = Instant.now();
    }

    public QuizCompletionId getId() {
        return id;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
