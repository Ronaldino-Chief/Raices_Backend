package com.raices.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class QuizCompletionId implements Serializable {

    @Column(name = "tourist_id", nullable = false)
    private Long touristId;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    public QuizCompletionId() {
    }

    public QuizCompletionId(Long touristId, Long quizId) {
        this.touristId = touristId;
        this.quizId = quizId;
    }

    public Long getTouristId() {
        return touristId;
    }

    public Long getQuizId() {
        return quizId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QuizCompletionId that)) {
            return false;
        }
        return Objects.equals(touristId, that.touristId) && Objects.equals(quizId, that.quizId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(touristId, quizId);
    }
}
