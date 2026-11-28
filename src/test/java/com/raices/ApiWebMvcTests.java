package com.raices;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.raices.config.TokenHasher;
import com.raices.controller.BusinessRequestController;
import com.raices.controller.CatalogController;
import com.raices.controller.HealthController;
import com.raices.controller.PassportController;
import com.raices.controller.QuizController;
import com.raices.controller.RewardController;
import com.raices.controller.RouteController;
import com.raices.controller.TouristSessionController;
import com.raices.controller.VisitController;
import com.raices.dto.BusinessRequestResultDto;
import com.raices.dto.CommunityDto;
import com.raices.dto.PassportDto;
import com.raices.dto.PassportLevel;
import com.raices.dto.PlaceDto;
import com.raices.dto.QuizDto;
import com.raices.dto.QuizResultDto;
import com.raices.dto.RedemptionDto;
import com.raices.dto.RewardDto;
import com.raices.dto.RouteCompletionDto;
import com.raices.dto.RouteDto;
import com.raices.dto.StoryDto;
import com.raices.dto.TouristSessionDto;
import com.raices.dto.VisitResultDto;
import com.raices.entity.BusinessRequestStatus;
import com.raices.entity.PlaceCategory;
import com.raices.entity.PlaceStatus;
import com.raices.entity.RedemptionStatus;
import com.raices.entity.RouteStatus;
import com.raices.entity.Tourist;
import com.raices.entity.TransportMode;
import com.raices.exception.ApiException;
import com.raices.repository.TouristRepository;
import com.raices.service.BusinessRequestService;
import com.raices.service.CatalogService;
import com.raices.service.PassportService;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        HealthController.class,
        CatalogController.class,
        TouristSessionController.class,
        RouteController.class,
        VisitController.class,
        PassportController.class,
        RewardController.class,
        QuizController.class,
        BusinessRequestController.class
})
@TestPropertySource(properties = {
        "raices.demo-mode=true",
        "raices.cors.allowed-origins=http://localhost:7357"
})
class ApiWebMvcTests {

    private static final String VALID_TOKEN = "valid-demo-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TouristRepository touristRepository;
    @MockitoBean
    private CatalogService catalogService;
    @MockitoBean
    private TouristSessionService sessionService;
    @MockitoBean
    private RouteService routeService;
    @MockitoBean
    private VisitService visitService;
    @MockitoBean
    private PassportService passportService;
    @MockitoBean
    private RewardService rewardService;
    @MockitoBean
    private QuizService quizService;
    @MockitoBean
    private BusinessRequestService businessRequestService;

    @BeforeEach
    void setUpAuth() throws Exception {
        Tourist t = new Tourist();
        Field idField = Tourist.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(t, 1L);
        t.setSessionTokenHash(TokenHasher.sha256Hex(VALID_TOKEN));
        when(touristRepository.findBySessionTokenHash(TokenHasher.sha256Hex(VALID_TOKEN)))
                .thenReturn(Optional.of(t));
    }

    @Test
    void publicEndpointsReturnAgreedContract() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        when(catalogService.getCommunities()).thenReturn(List.of(
                new CommunityDto(1L, "San Lorenzo", "Comunidad piloto", null)));
        mockMvc.perform(get("/api/v1/communities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("San Lorenzo"));

        when(catalogService.getActivePlacesByCommunity(1L)).thenReturn(List.of(
                new PlaceDto(1L, 1L, "Casa Museo Moto Méndez", PlaceCategory.CULTURE,
                        "Museo", null, null, null, null, 30, null, 10, true,
                        PlaceStatus.ACTIVE, false, null, null)));
        mockMvc.perform(get("/api/v1/communities/1/places"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("CULTURE"))
                .andExpect(jsonPath("$[0].latitude").doesNotExist());

        when(catalogService.getPublishedStoriesByCommunity(1L)).thenReturn(List.of(
                new StoryDto(1L, 1L, null, "Historia", "Contenido", null, null)));
        mockMvc.perform(get("/api/v1/communities/1/stories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Historia"));

        when(sessionService.createSession()).thenReturn(new TouristSessionDto(1L, VALID_TOKEN));
        mockMvc.perform(post("/api/v1/tourists/session"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.touristId").value(1))
                .andExpect(jsonPath("$.sessionToken").value(VALID_TOKEN));
    }

    @Test
    void personalEndpointsRejectMissingOrInvalidBearerTokenWith401() throws Exception {
        mockMvc.perform(get("/api/v1/passport"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/routes")
                        .header("Authorization", "Bearer unknown-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/places/1/quizzes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void routeVisitPassportFlowMatchesHttpStatusesAndJsonFields() throws Exception {
        when(routeService.createRoute(eq(1L), any())).thenReturn(
                new RouteDto(10L, 1L, "Historia y sabores", List.of(1L, 2L), TransportMode.WALKING, RouteStatus.PENDING));
        mockMvc.perform(post("/api/v1/routes")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Historia y sabores\",\"placeIds\":[1,2],\"transportMode\":\"WALKING\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("PENDING"));

        when(visitService.registerVisit(eq(1L), any())).thenReturn(
                new VisitOutcome(new VisitResultDto(5L, 1L, 10, 10L, 10L, true, false), true));
        mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placeId\":1,\"verificationMethod\":\"DEMO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stampUnlocked").value(true));

        when(visitService.registerVisit(eq(1L), any())).thenReturn(
                new VisitOutcome(new VisitResultDto(5L, 1L, 0, 10L, 10L, false, true), false));
        mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placeId\":1,\"verificationMethod\":\"DEMO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyVisited").value(true));

        when(routeService.completeRoute(1L, 10L)).thenReturn(
                new RouteCompletionDto(
                        new RouteDto(10L, 1L, "Historia y sabores", List.of(1L, 2L), TransportMode.WALKING, RouteStatus.COMPLETED),
                        20, 40L));
        mockMvc.perform(post("/api/v1/routes/10/complete")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earnedPoints").value(20))
                .andExpect(jsonPath("$.route.status").value("COMPLETED"));

        when(passportService.getPassport(1L)).thenReturn(
                new PassportDto(40L, 40L, List.of(1L, 2L), 1L, PassportLevel.EXPLORER));
        mockMvc.perform(get("/api/v1/passport")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("EXPLORER"));
    }

    @Test
    void p1EndpointsHideQuizAnswerInGetAndReturnUniformErrors() throws Exception {
        when(quizService.getQuizzesByPlace(1L)).thenReturn(List.of(
                new QuizDto(1L, 1L, "¿Pregunta?", List.of("A", "B"))));
        mockMvc.perform(get("/api/v1/places/1/quizzes")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("¿Pregunta?"))
                .andExpect(jsonPath("$[0].correctOption").doesNotExist())
                .andExpect(jsonPath("$[0].explanation").doesNotExist());

        when(quizService.answerQuiz(eq(1L), eq(1L), any())).thenReturn(
                new QuizResultDto(true, 0, "Explicación", 5, 45L));
        mockMvc.perform(post("/api/v1/quizzes/1/answer")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedOption\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.earnedPoints").value(5));

        when(rewardService.getActiveRewards()).thenReturn(List.of(
                new RewardDto(1L, null, "Postal digital", "Demo", 20, 100, true)));
        mockMvc.perform(get("/api/v1/rewards")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isDemo").value(true));

        when(rewardService.redeemReward(1L, 1L)).thenThrow(
                ApiException.conflict("INSUFFICIENT_POINTS", "Puntos insuficientes"));
        mockMvc.perform(post("/api/v1/rewards/1/redeem")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_POINTS"))
                .andExpect(jsonPath("$.message").value("Puntos insuficientes"));

        doReturn(new RedemptionOutcome(
                        new RedemptionDto(1L, 1L, "RAI-ABCD1234", 20, 20L, RedemptionStatus.ISSUED, true), true))
                .when(rewardService).redeemReward(1L, 1L);
        mockMvc.perform(post("/api/v1/rewards/1/redeem")
                        .header("Authorization", "Bearer " + VALID_TOKEN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code", notNullValue()))
                .andExpect(jsonPath("$.status").value("ISSUED"));

        when(businessRequestService.createBusinessRequest(any())).thenReturn(
                new BusinessRequestResultDto(1L, BusinessRequestStatus.PENDING));
        mockMvc.perform(post("/api/v1/business-requests")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"communityId\":1,\"name\":\"Rosquetes\",\"category\":\"GASTRONOMY\",\"description\":\"Artesanales\",\"contact\":\"71111111\",\"latitude\":null,\"longitude\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.contact").doesNotExist());
    }

    @Test
    void corsAndValidationErrorsBehaveAsSpecified() throws Exception {
        mockMvc.perform(options("/api/v1/visits")
                        .header("Origin", "http://localhost:7357")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization, content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:7357"));

        mockMvc.perform(options("/api/v1/visits")
                        .header("Origin", "http://localhost:7358")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/routes")
                        .header("Authorization", "Bearer " + VALID_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"placeIds\":[],\"transportMode\":\"WALKING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
