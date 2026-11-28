package com.raices.service;

import com.raices.dto.QuizAnswerRequest;
import com.raices.dto.QuizDto;
import com.raices.dto.QuizResultDto;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.Quiz;
import com.raices.entity.QuizCompletion;
import com.raices.entity.QuizCompletionId;
import com.raices.exception.ApiException;
import com.raices.repository.QuizCompletionRepository;
import com.raices.repository.QuizRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizService {

    private static final int QUIZ_POINTS = 5;

    private final QuizRepository quizRepository;
    private final QuizCompletionRepository quizCompletionRepository;
    private final CatalogService catalogService;
    private final PointLedgerService pointLedgerService;

    public QuizService(
            QuizRepository quizRepository,
            QuizCompletionRepository quizCompletionRepository,
            CatalogService catalogService,
            PointLedgerService pointLedgerService) {
        this.quizRepository = quizRepository;
        this.quizCompletionRepository = quizCompletionRepository;
        this.catalogService = catalogService;
        this.pointLedgerService = pointLedgerService;
    }

    @Transactional(readOnly = true)
    public List<QuizDto> getQuizzesByPlace(Long placeId) {
        catalogService.getAccessiblePlaceOrThrow(placeId);
        return quizRepository.findByPlaceIdOrderByIdAsc(placeId).stream()
                .map(QuizDto::from)
                .toList();
    }

    @Transactional
    public QuizResultDto answerQuiz(Long touristId, Long quizId, QuizAnswerRequest request) {
        pointLedgerService.lockTourist(touristId);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> ApiException.notFound("QUIZ_NOT_FOUND", "Trivia no encontrada"));

        catalogService.getAccessiblePlaceOrThrow(quiz.getPlaceId());

        int selectedOption = request.selectedOption();
        if (quiz.getOptions() == null || selectedOption >= quiz.getOptions().size()) {
            throw ApiException.badRequest("INVALID_OPTION", "La opción seleccionada no es válida");
        }

        boolean correct = selectedOption == quiz.getCorrectOption();
        int earnedPoints = 0;

        if (correct && !quizCompletionRepository.existsById(new QuizCompletionId(touristId, quizId))) {
            quizCompletionRepository.save(new QuizCompletion(touristId, quizId));
            pointLedgerService.recordTransaction(touristId, PointTransactionKind.QUIZ, quizId, QUIZ_POINTS);
            earnedPoints = QUIZ_POINTS;
        }

        long availablePoints = pointLedgerService.getBalance(touristId).availablePoints();
        return new QuizResultDto(
                correct,
                quiz.getCorrectOption(),
                quiz.getExplanation(),
                earnedPoints,
                availablePoints);
    }
}
