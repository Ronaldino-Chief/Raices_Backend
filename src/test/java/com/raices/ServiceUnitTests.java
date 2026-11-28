package com.raices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.raices.config.RaicesProperties;
import com.raices.config.TokenHasher;
import com.raices.dto.BusinessRequestResultDto;
import com.raices.dto.CreateBusinessRequest;
import com.raices.dto.CreateRouteRequest;
import com.raices.dto.CreateVisitRequest;
import com.raices.dto.PassportDto;
import com.raices.dto.PassportLevel;
import com.raices.dto.QuizAnswerRequest;
import com.raices.dto.QuizResultDto;
import com.raices.dto.RouteCompletionDto;
import com.raices.dto.RouteDto;
import com.raices.dto.TouristSessionDto;
import com.raices.entity.BusinessRequest;
import com.raices.entity.BusinessRequestCategory;
import com.raices.entity.BusinessRequestStatus;
import com.raices.entity.Place;
import com.raices.entity.PlaceCategory;
import com.raices.entity.PlaceStatus;
import com.raices.entity.PointTransaction;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.Quiz;
import com.raices.entity.QuizCompletion;
import com.raices.entity.QuizCompletionId;
import com.raices.entity.Redemption;
import com.raices.entity.RedemptionStatus;
import com.raices.entity.Reward;
import com.raices.entity.RouteStatus;
import com.raices.entity.RouteStop;
import com.raices.entity.Tourist;
import com.raices.entity.TouristRoute;
import com.raices.entity.TransportMode;
import com.raices.entity.VerificationMethod;
import com.raices.entity.Visit;
import com.raices.exception.ApiException;
import com.raices.repository.BusinessRequestRepository;
import com.raices.repository.CommunityRepository;
import com.raices.repository.PlaceRepository;
import com.raices.repository.PointTransactionRepository;
import com.raices.repository.QuizCompletionRepository;
import com.raices.repository.QuizRepository;
import com.raices.repository.RedemptionRepository;
import com.raices.repository.RewardRepository;
import com.raices.repository.RouteStopRepository;
import com.raices.repository.StoryRepository;
import com.raices.repository.TouristPointBalanceProjection;
import com.raices.repository.TouristRepository;
import com.raices.repository.TouristRouteRepository;
import com.raices.repository.VisitRepository;
import com.raices.service.BusinessRequestService;
import com.raices.service.CatalogService;
import com.raices.service.PassportService;
import com.raices.service.PointLedgerService;
import com.raices.service.QuizService;
import com.raices.service.RewardService;
import com.raices.service.RewardService.RedemptionOutcome;
import com.raices.service.RouteService;
import com.raices.service.TouristSessionService;
import com.raices.service.VisitService;
import com.raices.service.VisitService.VisitOutcome;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ServiceUnitTests {

    @Mock
    private CommunityRepository communityRepository;
    @Mock
    private PlaceRepository placeRepository;
    @Mock
    private StoryRepository storyRepository;
    @Mock
    private TouristRepository touristRepository;
    @Mock
    private TouristRouteRepository routeRepository;
    @Mock
    private RouteStopRepository stopRepository;
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private QuizRepository quizRepository;
    @Mock
    private QuizCompletionRepository quizCompletionRepository;
    @Mock
    private RewardRepository rewardRepository;
    @Mock
    private RedemptionRepository redemptionRepository;
    @Mock
    private PointTransactionRepository pointTransactionRepository;
    @Mock
    private BusinessRequestRepository businessRequestRepository;

    private RaicesProperties properties;
    private PointLedgerService pointLedgerService;
    private CatalogService catalogService;
    private TouristSessionService sessionService;
    private RouteService routeService;
    private VisitService visitService;
    private PassportService passportService;
    private RewardService rewardService;
    private QuizService quizService;
    private BusinessRequestService businessRequestService;

    @BeforeEach
    void setUp() {
        properties = new RaicesProperties();
        properties.setDemoMode(true);
        pointLedgerService = new PointLedgerService(touristRepository, pointTransactionRepository);
        catalogService = new CatalogService(communityRepository, placeRepository, storyRepository, properties);
        sessionService = new TouristSessionService(touristRepository);
        routeService = new RouteService(routeRepository, stopRepository, visitRepository, catalogService, pointLedgerService);
        visitService = new VisitService(visitRepository, catalogService, pointLedgerService, properties);
        passportService = new PassportService(pointLedgerService, visitRepository, routeRepository);
        rewardService = new RewardService(rewardRepository, redemptionRepository, pointLedgerService, properties);
        quizService = new QuizService(quizRepository, quizCompletionRepository, catalogService, pointLedgerService);
        businessRequestService = new BusinessRequestService(businessRequestRepository, catalogService);

        lenient().when(touristRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(tourist(1L)));
    }

    @Test
    void createSessionHashesTokenWithSha256Hex() {
        when(touristRepository.save(any(Tourist.class))).thenAnswer(inv -> {
            Tourist t = inv.getArgument(0);
            setId(t, 42L);
            return t;
        });

        TouristSessionDto dto = sessionService.createSession();

        assertEquals(42L, dto.touristId());
        assertFalse(dto.sessionToken().contains("="));
        ArgumentCaptor<Tourist> captor = ArgumentCaptor.forClass(Tourist.class);
        verify(touristRepository).save(captor.capture());
        String storedHash = captor.getValue().getSessionTokenHash();
        assertNotEquals(dto.sessionToken(), storedHash);
        assertEquals(64, storedHash.length());
        assertEquals(TokenHasher.sha256Hex(dto.sessionToken()), storedHash);
    }

    @Test
    void catalogHidesDemoPlacesWhenDemoModeFalse() {
        properties.setDemoMode(false);
        when(communityRepository.existsById(1L)).thenReturn(true);
        when(placeRepository.findByCommunityIdAndStatusAndIsDemoFalseOrderByIdAsc(1L, PlaceStatus.ACTIVE))
                .thenReturn(List.of(place(1L, 1L, PlaceCategory.CULTURE, 10, false)));

        var places = catalogService.getActivePlacesByCommunity(1L);

        assertEquals(1, places.size());
        verify(placeRepository).findByCommunityIdAndStatusAndIsDemoFalseOrderByIdAsc(1L, PlaceStatus.ACTIVE);
    }

    @Test
    void registerVisitRejectsGpsAndDisabledDemoMode() {
        ApiException gpsEx = assertThrows(ApiException.class,
                () -> visitService.registerVisit(1L, new CreateVisitRequest(1L, VerificationMethod.GPS)));
        assertEquals(HttpStatus.BAD_REQUEST, gpsEx.getStatus());

        properties.setDemoMode(false);
        ApiException demoDisabledEx = assertThrows(ApiException.class,
                () -> visitService.registerVisit(1L, new CreateVisitRequest(1L, VerificationMethod.DEMO)));
        assertEquals(HttpStatus.BAD_REQUEST, demoDisabledEx.getStatus());
    }

    @Test
    void registerVisitHandlesPublicServiceZeroPointsAndDuplicates() {
        Place publicBathroom = place(3L, 1L, PlaceCategory.PUBLIC_SERVICE, 0, false);
        when(placeRepository.findByIdAndStatus(3L, PlaceStatus.ACTIVE)).thenReturn(Optional.of(publicBathroom));
        when(visitRepository.findByTouristIdAndPlaceId(1L, 3L)).thenReturn(Optional.empty());
        when(visitRepository.save(any(Visit.class))).thenAnswer(inv -> {
            Visit v = inv.getArgument(0);
            setId(v, 99L);
            return v;
        });
        when(pointTransactionRepository.findBalanceByTouristId(1L)).thenReturn(Optional.of(balance(0L, 0L)));

        VisitOutcome first = visitService.registerVisit(1L, new CreateVisitRequest(3L, VerificationMethod.DEMO));
        assertTrue(first.created());
        assertEquals(0, first.result().earnedPoints());
        assertTrue(first.result().stampUnlocked());
        assertFalse(first.result().alreadyVisited());
        verify(pointTransactionRepository, never()).save(any(PointTransaction.class));

        Visit existing = new Visit();
        setId(existing, 99L);
        existing.setTouristId(1L);
        existing.setPlaceId(3L);
        existing.setEarnedPoints(0);
        when(visitRepository.findByTouristIdAndPlaceId(1L, 3L)).thenReturn(Optional.of(existing));

        VisitOutcome duplicate = visitService.registerVisit(1L, new CreateVisitRequest(3L, VerificationMethod.DEMO));
        assertFalse(duplicate.created());
        assertEquals(99L, duplicate.result().visitId());
        assertEquals(0, duplicate.result().earnedPoints());
        assertFalse(duplicate.result().stampUnlocked());
        assertTrue(duplicate.result().alreadyVisited());
    }

    @Test
    void routeCreationValidatesDistinctSameCommunityAndCompleteGrantsSingleBonus() {
        Place p1 = place(1L, 1L, PlaceCategory.CULTURE, 10, false);
        Place p2 = place(2L, 1L, PlaceCategory.CULTURE, 10, false);
        Place pOtherCommunity = place(5L, 2L, PlaceCategory.CULTURE, 10, false);

        ApiException dupEx = assertThrows(ApiException.class,
                () -> routeService.createRoute(1L, new CreateRouteRequest("Dup", List.of(1L, 1L), TransportMode.WALKING)));
        assertEquals(HttpStatus.BAD_REQUEST, dupEx.getStatus());

        when(placeRepository.findAllByIdInAndStatus(List.of(1L, 5L), PlaceStatus.ACTIVE)).thenReturn(List.of(p1, pOtherCommunity));
        ApiException diffCommEx = assertThrows(ApiException.class,
                () -> routeService.createRoute(1L, new CreateRouteRequest("Mix", List.of(1L, 5L), TransportMode.WALKING)));
        assertEquals(HttpStatus.BAD_REQUEST, diffCommEx.getStatus());

        TouristRoute route = new TouristRoute();
        setId(route, 10L);
        route.setTouristId(1L);
        route.setCommunityId(1L);
        route.setName("Historia");
        route.setTransportMode(TransportMode.WALKING);
        route.setStatus(RouteStatus.PENDING);

        when(routeRepository.findByIdAndTouristId(10L, 1L)).thenReturn(Optional.of(route));
        when(stopRepository.findByRouteIdOrderByStopOrderAsc(10L)).thenReturn(List.of(stop(10L, 1L, 1), stop(10L, 2L, 2)));

        ApiException notStartedEx = assertThrows(ApiException.class, () -> routeService.completeRoute(1L, 10L));
        assertEquals(HttpStatus.CONFLICT, notStartedEx.getStatus());

        when(routeRepository.save(any(TouristRoute.class))).thenAnswer(inv -> inv.getArgument(0));
        RouteDto started = routeService.startRoute(1L, 10L);
        assertEquals(RouteStatus.IN_PROGRESS, started.status());

        when(visitRepository.countByTouristIdAndPlaceIdIn(eq(1L), anyCollection())).thenReturn(1L);
        ApiException incompleteVisitsEx = assertThrows(ApiException.class, () -> routeService.completeRoute(1L, 10L));
        assertEquals(HttpStatus.CONFLICT, incompleteVisitsEx.getStatus());

        when(visitRepository.countByTouristIdAndPlaceIdIn(eq(1L), anyCollection())).thenReturn(2L);
        when(placeRepository.findAllByIdInAndStatus(List.of(1L, 2L), PlaceStatus.ACTIVE)).thenReturn(List.of(p1, p2));
        when(pointTransactionRepository.existsByTouristIdAndKind(1L, PointTransactionKind.ROUTE_BONUS)).thenReturn(false);
        when(pointTransactionRepository.findBalanceByTouristId(1L)).thenReturn(Optional.of(balance(40L, 40L)));

        RouteCompletionDto completed = routeService.completeRoute(1L, 10L);
        assertEquals(RouteStatus.COMPLETED, completed.route().status());
        assertEquals(20, completed.earnedPoints());
        assertEquals(40L, completed.availablePoints());

        RouteCompletionDto repeated = routeService.completeRoute(1L, 10L);
        assertEquals(0, repeated.earnedPoints());
    }

    @Test
    void passportComputesLevelThresholds() {
        assertEquals(PassportLevel.VISITOR, PassportLevel.fromTotalEarnedPoints(29));
        assertEquals(PassportLevel.EXPLORER, PassportLevel.fromTotalEarnedPoints(30));
        assertEquals(PassportLevel.CONNOISSEUR, PassportLevel.fromTotalEarnedPoints(60));
        assertEquals(PassportLevel.CULTURAL_AMBASSADOR, PassportLevel.fromTotalEarnedPoints(100));

        when(pointTransactionRepository.findBalanceByTouristId(1L)).thenReturn(Optional.of(balance(65L, 45L)));
        when(visitRepository.findByTouristIdOrderByIdAsc(1L)).thenReturn(List.of());
        when(routeRepository.countByTouristIdAndStatus(1L, RouteStatus.COMPLETED)).thenReturn(1L);

        PassportDto passport = passportService.getPassport(1L);
        assertEquals(PassportLevel.CONNOISSEUR, passport.level());
        assertEquals(65L, passport.totalEarnedPoints());
        assertEquals(45L, passport.availablePoints());
    }

    @Test
    void rewardRedemptionHandlesInsufficientPointsOutOfStockAndIdempotency() {
        Reward reward = new Reward();
        setId(reward, 1L);
        reward.setTitle("Postal");
        reward.setDescription("Demo");
        reward.setRequiredPoints(20);
        reward.setStock(1);
        reward.setActive(true);
        reward.setIsDemo(true);

        when(rewardRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(reward));
        when(redemptionRepository.findByTouristIdAndRewardId(1L, 1L)).thenReturn(Optional.empty());
        when(pointTransactionRepository.findBalanceByTouristId(1L)).thenReturn(Optional.of(balance(10L, 10L)));

        ApiException insufficient = assertThrows(ApiException.class, () -> rewardService.redeemReward(1L, 1L));
        assertEquals("INSUFFICIENT_POINTS", insufficient.getCode());
        assertEquals(HttpStatus.CONFLICT, insufficient.getStatus());

        when(pointTransactionRepository.findBalanceByTouristId(1L)).thenReturn(Optional.of(balance(40L, 40L)),
                Optional.of(balance(40L, 20L)));
        when(redemptionRepository.save(any(Redemption.class))).thenAnswer(inv -> {
            Redemption r = inv.getArgument(0);
            setId(r, 7L);
            return r;
        });

        RedemptionOutcome first = rewardService.redeemReward(1L, 1L);
        assertTrue(first.created());
        assertEquals(0, reward.getStock());
        assertEquals(20L, first.result().availablePoints());

        Redemption saved = new Redemption();
        setId(saved, 7L);
        saved.setTouristId(1L);
        saved.setRewardId(1L);
        saved.setSpentPoints(20);
        saved.setCode(first.result().code());
        saved.setStatus(RedemptionStatus.ISSUED);
        when(redemptionRepository.findByTouristIdAndRewardId(1L, 1L)).thenReturn(Optional.of(saved));

        RedemptionOutcome duplicate = rewardService.redeemReward(1L, 1L);
        assertFalse(duplicate.created());
        assertEquals(first.result().code(), duplicate.result().code());
    }

    @Test
    void quizAllowsRetryAfterWrongAnswerAndAwardsPointsOnce() {
        Place p = place(1L, 1L, PlaceCategory.CULTURE, 10, false);
        Quiz quiz = new Quiz();
        setId(quiz, 5L);
        quiz.setPlaceId(1L);
        quiz.setQuestion("¿Quién fue Moto Méndez?");
        quiz.setOptions(List.of("Guerrillero patriota", "Navegante"));
        quiz.setCorrectOption(0);
        quiz.setExplanation("Héroe de la independencia en Tarija.");

        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));
        when(placeRepository.findByIdAndStatus(1L, PlaceStatus.ACTIVE)).thenReturn(Optional.of(p));
        when(pointTransactionRepository.findBalanceByTouristId(1L))
                .thenReturn(Optional.of(balance(0L, 0L)), Optional.of(balance(5L, 5L)), Optional.of(balance(5L, 5L)));

        QuizResultDto wrong = quizService.answerQuiz(1L, 5L, new QuizAnswerRequest(1));
        assertFalse(wrong.correct());
        assertEquals(0, wrong.earnedPoints());
        verify(quizCompletionRepository, never()).save(any());

        when(quizCompletionRepository.existsById(new QuizCompletionId(1L, 5L))).thenReturn(false, true);
        QuizResultDto right = quizService.answerQuiz(1L, 5L, new QuizAnswerRequest(0));
        assertTrue(right.correct());
        assertEquals(5, right.earnedPoints());
        verify(quizCompletionRepository).save(any(QuizCompletion.class));

        QuizResultDto repeatedRight = quizService.answerQuiz(1L, 5L, new QuizAnswerRequest(0));
        assertTrue(repeatedRight.correct());
        assertEquals(0, repeatedRight.earnedPoints());
    }

    @Test
    void businessRequestValidatesPairedCoordinatesAndSavesPending() {
        ApiException halfCoords = assertThrows(ApiException.class,
                () -> businessRequestService.createBusinessRequest(
                        new CreateBusinessRequest(1L, "Empanadas", BusinessRequestCategory.GASTRONOMY,
                                "Tradicionales", "70000000", -21.4, null)));
        assertEquals(HttpStatus.BAD_REQUEST, halfCoords.getStatus());

        when(communityRepository.existsById(1L)).thenReturn(true);
        when(businessRequestRepository.save(any(BusinessRequest.class))).thenAnswer(inv -> {
            BusinessRequest br = inv.getArgument(0);
            setId(br, 3L);
            return br;
        });

        BusinessRequestResultDto created = businessRequestService.createBusinessRequest(
                new CreateBusinessRequest(1L, "Empanadas", BusinessRequestCategory.GASTRONOMY,
                        "Tradicionales", "70000000", null, null));
        assertEquals(3L, created.id());
        assertEquals(BusinessRequestStatus.PENDING, created.status());
    }

    private static Tourist tourist(Long id) {
        Tourist t = new Tourist();
        setId(t, id);
        t.setSessionTokenHash("a".repeat(64));
        return t;
    }

    private static Place place(Long id, Long communityId, PlaceCategory category, int points, boolean isDemo) {
        Place p = new Place();
        setId(p, id);
        p.setCommunityId(communityId);
        p.setName("Lugar " + id);
        p.setCategory(category);
        p.setVisitPoints(points);
        p.setRewardEligible(points > 0);
        p.setStatus(PlaceStatus.ACTIVE);
        p.setIsDemo(isDemo);
        return p;
    }

    private static RouteStop stop(Long routeId, Long placeId, int order) {
        RouteStop stop = new RouteStop();
        stop.setRouteId(routeId);
        stop.setCommunityId(1L);
        stop.setPlaceId(placeId);
        stop.setStopOrder(order);
        return stop;
    }

    private static TouristPointBalanceProjection balance(long earned, long available) {
        return new TouristPointBalanceProjection() {
            @Override
            public Long getTotalEarnedPoints() {
                return earned;
            }

            @Override
            public Long getAvailablePoints() {
                return available;
            }
        };
    }

    private static void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
