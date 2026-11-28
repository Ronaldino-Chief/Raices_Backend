package com.raices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.raices.entity.Place;
import com.raices.entity.PlaceCategory;
import com.raices.entity.PlaceStatus;
import com.raices.entity.Quiz;
import com.raices.entity.Reward;
import com.raices.repository.PlaceRepository;
import com.raices.repository.PointTransactionRepository;
import com.raices.repository.QuizRepository;
import com.raices.repository.RewardRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * End-to-end integration test against real PostgreSQL with ddl-auto=validate.
 * Run with RAICES_PG_TEST=true against a database initialized with raices.sql.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named = "RAICES_PG_TEST", matches = "true")
class RaicesPostgresIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void fullHackathonAcceptanceFlowAgainstRealPostgres() throws Exception {
        // Public endpoints
        HttpResponse<String> health = get("/api/v1/health", null);
        assertEquals(200, health.statusCode());
        assertEquals("UP", json(health).get("status").asText());

        HttpResponse<String> communities = get("/api/v1/communities", null);
        assertEquals(200, communities.statusCode());
        assertTrue(json(communities).size() >= 1);

        HttpResponse<String> placesResp = get("/api/v1/communities/1/places", null);
        assertEquals(200, placesResp.statusCode());
        JsonNode places = json(placesResp);
        assertTrue(places.size() >= 3);
        long place1 = places.get(0).get("id").asLong();
        long place2 = places.get(1).get("id").asLong();

        // Create two distinct sessions
        JsonNode s1 = json(post("/api/v1/tourists/session", null, null));
        JsonNode s2 = json(post("/api/v1/tourists/session", null, null));
        String token1 = s1.get("sessionToken").asText();
        String token2 = s2.get("sessionToken").asText();
        long tourist1Id = s1.get("touristId").asLong();
        assertFalse(token1.equals(token2));

        // Invalid token -> 401
        assertEquals(401, get("/api/v1/passport", "invalid-token").statusCode());

        // Create route for tourist 1
        HttpResponse<String> routeResp = post("/api/v1/routes", token1,
                "{\"name\":\"Ruta San Lorenzo\",\"placeIds\":[" + place1 + "," + place2 + "],\"transportMode\":\"WALKING\"}");
        assertEquals(201, routeResp.statusCode());
        long routeId = json(routeResp).get("id").asLong();

        // Tourist 2 cannot access tourist 1's route -> 404
        assertEquals(404, post("/api/v1/routes/" + routeId + "/start", token2, null).statusCode());

        // Start route
        assertEquals(200, post("/api/v1/routes/" + routeId + "/start", token1, null).statusCode());
        // Complete before visits -> 409
        assertEquals(409, post("/api/v1/routes/" + routeId + "/complete", token1, null).statusCode());

        // Visit both stops + duplicate visit
        HttpResponse<String> v1 = post("/api/v1/visits", token1,
                "{\"placeId\":" + place1 + ",\"verificationMethod\":\"DEMO\"}");
        assertEquals(201, v1.statusCode());
        assertEquals(10, json(v1).get("earnedPoints").asInt());

        HttpResponse<String> v1Dup = post("/api/v1/visits", token1,
                "{\"placeId\":" + place1 + ",\"verificationMethod\":\"DEMO\"}");
        assertEquals(200, v1Dup.statusCode());
        assertEquals(0, json(v1Dup).get("earnedPoints").asInt());
        assertTrue(json(v1Dup).get("alreadyVisited").asBoolean());

        HttpResponse<String> v2 = post("/api/v1/visits", token1,
                "{\"placeId\":" + place2 + ",\"verificationMethod\":\"DEMO\"}");
        assertEquals(201, v2.statusCode());

        // Complete route -> +20 bonus, repeat complete -> 0
        HttpResponse<String> completed = post("/api/v1/routes/" + routeId + "/complete", token1, null);
        assertEquals(200, completed.statusCode());
        assertEquals(20, json(completed).get("earnedPoints").asInt());
        assertEquals(40, json(completed).get("availablePoints").asLong());

        HttpResponse<String> completedRepeat = post("/api/v1/routes/" + routeId + "/complete", token1, null);
        assertEquals(200, completedRepeat.statusCode());
        assertEquals(0, json(completedRepeat).get("earnedPoints").asInt());

        // Second route does NOT give a second ROUTE_BONUS
        HttpResponse<String> route2Resp = post("/api/v1/routes", token1,
                "{\"name\":\"Segunda ruta\",\"placeIds\":[" + place1 + "," + place2 + "],\"transportMode\":\"DRIVING\"}");
        long route2Id = json(route2Resp).get("id").asLong();
        post("/api/v1/routes/" + route2Id + "/start", token1, null);
        HttpResponse<String> route2Completed = post("/api/v1/routes/" + route2Id + "/complete", token1, null);
        assertEquals(200, route2Completed.statusCode());
        assertEquals(0, json(route2Completed).get("earnedPoints").asInt());

        // Public service place awards 0 points and creates no ledger row
        Place pubService = new Place();
        pubService.setCommunityId(1L);
        pubService.setName("Baño público demo");
        pubService.setCategory(PlaceCategory.PUBLIC_SERVICE);
        pubService.setDescription("Servicio de prueba");
        pubService.setVisitPoints(0);
        pubService.setRewardEligible(false);
        pubService.setStatus(PlaceStatus.ACTIVE);
        pubService.setIsDemo(true);
        pubService = placeRepository.save(pubService);

        HttpResponse<String> pubVisit = post("/api/v1/visits", token1,
                "{\"placeId\":" + pubService.getId() + ",\"verificationMethod\":\"DEMO\"}");
        assertEquals(201, pubVisit.statusCode());
        assertEquals(0, json(pubVisit).get("earnedPoints").asInt());

        // Quiz test
        Quiz quiz = new Quiz();
        quiz.setPlaceId(place1);
        quiz.setQuestion("¿Prueba?");
        quiz.setOptions(List.of("Correcta", "Incorrecta"));
        quiz.setCorrectOption(0);
        quiz.setExplanation("Explicación");
        quiz = quizRepository.save(quiz);

        HttpResponse<String> quizzes = get("/api/v1/places/" + place1 + "/quizzes", token1);
        assertEquals(200, quizzes.statusCode());
        assertFalse(json(quizzes).get(0).has("correctOption"));

        HttpResponse<String> rightQuiz = post("/api/v1/quizzes/" + quiz.getId() + "/answer", token1,
                "{\"selectedOption\":0}");
        assertEquals(200, rightQuiz.statusCode());
        assertEquals(5, json(rightQuiz).get("earnedPoints").asInt());

        HttpResponse<String> repeatQuiz = post("/api/v1/quizzes/" + quiz.getId() + "/answer", token1,
                "{\"selectedOption\":0}");
        assertEquals(200, repeatQuiz.statusCode());
        assertEquals(0, json(repeatQuiz).get("earnedPoints").asInt());

        // Concurrent redemptions on a stock=1 reward using two tourists with sufficient balance
        Reward singleStockReward = new Reward();
        singleStockReward.setTitle("Premio único concurrente");
        singleStockReward.setDescription("Stock 1");
        singleStockReward.setRequiredPoints(40);
        singleStockReward.setStock(1);
        singleStockReward.setActive(true);
        singleStockReward.setIsDemo(true);
        singleStockReward = rewardRepository.save(singleStockReward);

        // Give tourist 2 enough points (45) via visits + route
        post("/api/v1/visits", token2, "{\"placeId\":" + place1 + ",\"verificationMethod\":\"DEMO\"}");
        post("/api/v1/visits", token2, "{\"placeId\":" + place2 + ",\"verificationMethod\":\"DEMO\"}");
        long t2Route = json(post("/api/v1/routes", token2,
                "{\"name\":\"T2\",\"placeIds\":[" + place1 + "," + place2 + "],\"transportMode\":\"WALKING\"}"))
                .get("id").asLong();
        post("/api/v1/routes/" + t2Route + "/start", token2, null);
        post("/api/v1/routes/" + t2Route + "/complete", token2, null);

        long targetRewardId = singleStockReward.getId();
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Callable<Integer>> tasks = List.of(
                () -> {
                    startGate.await();
                    return post("/api/v1/rewards/" + targetRewardId + "/redeem", token1, null).statusCode();
                },
                () -> {
                    startGate.await();
                    return post("/api/v1/rewards/" + targetRewardId + "/redeem", token2, null).statusCode();
                }
        );
        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> c : tasks) {
            futures.add(pool.submit(c));
        }
        startGate.countDown();
        List<Integer> codes = List.of(futures.get(0).get(), futures.get(1).get());
        pool.shutdown();

        assertEquals(1, codes.stream().filter(c -> c == 201).count());
        assertEquals(1, codes.stream().filter(c -> c == 409).count());
        Reward reloadedReward = rewardRepository.findById(targetRewardId).orElseThrow();
        assertEquals(0, reloadedReward.getStock());

        var balance = pointTransactionRepository.findBalanceByTouristId(tourist1Id).orElseThrow();
        assertTrue(balance.getAvailablePoints() >= 0);

        // Business request remains PENDING and does not appear in places
        HttpResponse<String> brResp = post("/api/v1/business-requests", token1,
                "{\"communityId\":1,\"name\":\"Emprendimiento Pendiente\",\"category\":\"CRAFTS\",\"description\":\"Artesanías\",\"contact\":\"71234567\",\"latitude\":null,\"longitude\":null}");
        assertEquals(201, brResp.statusCode());
        assertEquals("PENDING", json(brResp).get("status").asText());

        String placesAfter = get("/api/v1/communities/1/places", null).body();
        assertFalse(placesAfter.contains("Emprendimiento Pendiente"));
        assertNotNull(json(get("/api/v1/passport", token1)).get("level"));
    }

    private HttpResponse<String> get(String path, String bearer) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String bearer, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .POST(body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response) throws Exception {
        return objectMapper.readTree(response.body());
    }
}
