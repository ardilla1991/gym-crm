package com.epam.training.gym;

import com.epam.training.gym.api.rest.TestPaths;
import com.epam.training.gym.api.rest.auth.TestAuth;
import com.epam.training.gym.model.auth.LoginPolicy;
import com.epam.training.gym.model.validation.FieldLimits;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts the whole application once on a free port and calls it over HTTP: no mocks, H2 with data.sql.
 * The tests add new users and change the existing ones only below the block limit
 * (one failed login of Jessica.Wilson), so their order does not matter.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class GymApplicationTest {

    /** A trainee from data.sql. */
    private static final String EMILY_PASSWORD = TestAuth.basic("Emily.Johnson", "Hq5sW1dF6y");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    /** The default of gym.cors.allowed-origins in application.yml. */
    private static final String ALLOWED_ORIGIN = "http://localhost:3000";

    @LocalServerPort
    private int port;

    @Test
    void start_serverAnswersHealthCheck() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.HEALTH, null, null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("UP"));
        // TransactionIdFilter is registered: every response carries the id
        assertTrue(response.headers().firstValue("X-Transaction-Id").isPresent());
    }

    @Test
    void actuatorHealth_isUpWithDetailsAndNoSignIn() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.ACTUATOR_HEALTH, null, null);

        assertEquals(200, response.statusCode());
        JsonNode health = JSON.readTree(response.body());
        assertEquals("UP", health.get("status").asString());
        assertEquals("UP", health.at("/components/db/status").asString());
        assertEquals("UP", health.at("/components/trainingTypes/status").asString());
        assertEquals("UP", health.at("/components/memory/status").asString());
    }

    @Test
    void actuatorPrometheus_showsCustomMetrics() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.ACTUATOR_PROMETHEUS, null, null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("gym_registrations_total{role=\"trainee\"}"), response.body());
        assertTrue(response.body().contains("gym_trainings_added_total"));
        assertTrue(response.body().contains("gym_authentication_failures_total"));
    }

    @Test
    void start_servesOpenApiDocumentation() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.API_DOCS, null, null);

        // springdoc read our annotations: the title and the endpoints are in the OpenAPI JSON
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Gym CRM API"));
        assertTrue(response.body().contains("/api/v1/trainees/{username}"));

        // Errors are documented with the real error body, success with its own DTO
        JsonNode docs = JSON.readTree(response.body());
        JsonNode profile = docs.at("/paths/~1api~1v1~1trainees~1{username}/get/responses");
        assertEquals("#/components/schemas/ApiError",
                profile.at("/404/content/application~1json/schema/$ref").asString());
        assertEquals("#/components/schemas/ApiError",
                profile.at("/401/content/application~1json/schema/$ref").asString());
        assertTrue(docs.at("/components/schemas/ApiError/properties").has("message"));
        assertFalse(profile.at("/200").toString().contains("ApiError"));

        // Login takes the password from the Authorization header, not from query parameters
        JsonNode loginParameters = docs.at("/paths/~1api~1v1~1login/get/parameters");
        assertFalse(loginParameters.toString().contains("password"), loginParameters.toString());
        assertEquals("basic", docs.at("/components/securitySchemes/basicAuth/scheme").asString());
        assertEquals("bearer", docs.at("/components/securitySchemes/bearerAuth/scheme").asString());
        assertTrue(docs.at("/paths/~1api~1v1~1login/get/security").toString().contains("basicAuth"));
        assertTrue(docs.at("/paths/~1api~1v1~1trainees~1{username}/put/security").toString().contains("bearerAuth"));

        // Names are required and limited in the documentation too, not only in the validation
        for (String request : List.of("TraineeRegistrationRequest", "TrainerRegistrationRequest",
                "UpdateTraineeRequest", "UpdateTrainerRequest")) {
            JsonNode schema = docs.at("/components/schemas/" + request);
            assertTrue(schema.path("required").toString().contains("\"firstName\""), request + ": " + schema);
            assertTrue(schema.path("required").toString().contains("\"lastName\""), request + ": " + schema);
            assertEquals(FieldLimits.NAME_MAX, schema.at("/properties/firstName/maxLength").asInt(), request);
        }
    }

    @Test
    void invalidToken_invalidBody_returnsUnauthorized() throws Exception {
        HttpResponse<String> response = send("PUT", TestPaths.TRAINEES + "/Emily.Johnson", "Bearer not-a-token", "{}");

        assertEquals(401, response.statusCode());
        assertEquals("Invalid or expired token", JSON.readTree(response.body()).get("message").asString());
    }

    @Test
    void passwordOnApiCall_isNotAccepted() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.TRAINEES + "/Emily.Johnson", EMILY_PASSWORD, null);

        assertEquals(401, response.statusCode());
        assertEquals("Bearer", response.headers().firstValue("WWW-Authenticate").orElse(null));
    }

    @Test
    void login_wrongPassword_returnsUnauthorized() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.LOGIN, TestAuth.basic("Jessica.Wilson", "wrong"), null);

        assertEquals(401, response.statusCode());
        assertEquals("Basic realm=\"Gym CRM\"", response.headers().firstValue("WWW-Authenticate").orElse(null));
    }

    @Test
    void failedLogins_blockTheUserEvenWithTheRightPassword() throws Exception {
        HttpResponse<String> registered = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Brute\", \"lastName\": \"Force\"}");
        JsonNode credentials = JSON.readTree(registered.body());
        String username = credentials.get("username").asString();
        for (int i = 0; i < 3; i++) {
            assertEquals(401, send("GET", TestPaths.LOGIN, TestAuth.basic(username, "wrongPass1"), null).statusCode());
        }

        HttpResponse<String> rightPassword = send("GET", TestPaths.LOGIN,
                TestAuth.basic(username, credentials.get("password").asString()), null);

        assertEquals(429, rightPassword.statusCode());
        assertEquals("User is blocked for 5 minutes after 3 failed logins",
                JSON.readTree(rightPassword.body()).get("message").asString());
    }

    @Test
    void parallelFailedLogins_blockTheUser() throws Exception {
        HttpResponse<String> registered = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Parallel\", \"lastName\": \"Logins\"}");
        JsonNode credentials = JSON.readTree(registered.body());
        String username = credentials.get("username").asString();
        HttpRequest wrongLogin = HttpRequest.newBuilder(URI.create("http://localhost:" + port + TestPaths.LOGIN))
                .header("Authorization", TestAuth.basic(username, "wrongPass1"))
                .build();
        HttpClient client = HttpClient.newHttpClient();

        List<CompletableFuture<HttpResponse<Void>>> wrongLogins = IntStream.range(0, 6)
                .mapToObj(i -> client.sendAsync(wrongLogin, HttpResponse.BodyHandlers.discarding()))
                .toList();
        CompletableFuture.allOf(wrongLogins.toArray(CompletableFuture[]::new)).join();

        HttpResponse<String> rightPassword = send("GET", TestPaths.LOGIN,
                TestAuth.basic(username, credentials.get("password").asString()), null);
        assertEquals(429, rightPassword.statusCode());
    }

    @Test
    void noAuthorizationHeader_returnsUnauthorizedWithApiError() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.TRAINEES + "/Emily.Johnson", null, null);

        assertEquals(401, response.statusCode());
        assertEquals("Bearer", response.headers().firstValue("WWW-Authenticate").orElse(null));
        assertEquals("Authentication required", JSON.readTree(response.body()).get("message").asString());
    }

    @Test
    void invalidToken_anotherUsersData_returnsUnauthorizedNotForbidden() throws Exception {
        HttpResponse<String> response = send("PUT", TestPaths.TRAINEES + "/Michael.Brown/trainers",
                "Bearer not-a-token", "{\"trainerUsernames\": []}");

        assertEquals(401, response.statusCode());
    }

    @Test
    void registrationPath_otherMethodWithoutSignIn_returnsUnauthorized() throws Exception {
        HttpResponse<String> response = send("GET", TestPaths.TRAINEES, null, null);

        assertEquals(401, response.statusCode());
    }

    @Test
    void registrationToken_and_loginToken_openOwnProfile() throws Exception {
        HttpResponse<String> registered = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Full\", \"lastName\": \"Stack\"}");
        assertEquals(201, registered.statusCode());
        JsonNode credentials = JSON.readTree(registered.body());
        String username = credentials.get("username").asString();
        assertEquals("Full.Stack", username);

        // The generated username also works in the profile path
        HttpResponse<String> withRegistrationToken = send("GET", TestPaths.TRAINEES + "/" + username,
                "Bearer " + credentials.get("token").asString(), null);
        HttpResponse<String> withLoginToken = send("GET", TestPaths.TRAINEES + "/" + username,
                bearer(username, credentials.get("password").asString()), null);

        assertEquals(200, withRegistrationToken.statusCode());
        assertEquals(200, withLoginToken.statusCode());
    }

    @Test
    void logout_revokesOnlyThisToken() throws Exception {
        String signedOut = bearer("David.Miller", "Xk3mP9qL2w");
        String other = bearer("David.Miller", "Xk3mP9qL2w");

        HttpResponse<String> logout = send("POST", TestPaths.LOGOUT, signedOut, null);

        assertEquals(204, logout.statusCode());
        HttpResponse<String> afterLogout = send("GET", TestPaths.TRAINERS + "/David.Miller", signedOut, null);
        assertEquals(401, afterLogout.statusCode());
        assertEquals("Invalid or expired token", JSON.readTree(afterLogout.body()).get("message").asString());
        assertEquals(200, send("GET", TestPaths.TRAINERS + "/David.Miller", other, null).statusCode());
    }

    @Test
    void tokenOfDeletedProfile_doesNotWorkForNewUserWithSameUsername() throws Exception {
        String registration = "{\"firstName\": \"Once\", \"lastName\": \"Again\"}";
        String oldToken = "Bearer " + JSON.readTree(send("POST", TestPaths.TRAINEES, null, registration).body())
                .get("token").asString();
        assertEquals(200, send("DELETE", TestPaths.TRAINEES + "/Once.Again", oldToken, null).statusCode());
        JsonNode newUser = JSON.readTree(send("POST", TestPaths.TRAINEES, null, registration).body());
        assertEquals("Once.Again", newUser.get("username").asString());

        HttpResponse<String> withOldToken = send("GET", TestPaths.TRAINEES + "/Once.Again", oldToken, null);
        HttpResponse<String> withNewToken = send("GET", TestPaths.TRAINEES + "/Once.Again",
                "Bearer " + newUser.get("token").asString(), null);

        assertEquals(401, withOldToken.statusCode());
        assertEquals(200, withNewToken.statusCode());
    }

    @Test
    void logout_withoutToken_isUnauthorized() throws Exception {
        HttpResponse<String> response = send("POST", TestPaths.LOGOUT, null, null);

        assertEquals(401, response.statusCode());
        assertEquals("Authentication required", JSON.readTree(response.body()).get("message").asString());
    }

    @Test
    void logout_invalidToken_isUnauthorized() throws Exception {
        assertEquals(401, send("POST", TestPaths.LOGOUT, "Bearer not-a-token", null).statusCode());
    }

    @Test
    void changePassword_oldPasswordInBody_newPasswordSignsIn() throws Exception {
        JsonNode credentials = JSON.readTree(send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Pass\", \"lastName\": \"Change\"}").body());
        String username = credentials.get("username").asString();
        String oldPassword = credentials.get("password").asString();

        HttpResponse<String> changed = send("PUT", TestPaths.CHANGE_PASSWORD, "Bearer " + credentials.get("token").asString(),
                "{\"oldPassword\": \"" + oldPassword + "\", \"newPassword\": \"newSecret1\"}");

        assertEquals(200, changed.statusCode());
        assertEquals(200, send("GET", TestPaths.LOGIN, TestAuth.basic(username, "newSecret1"), null).statusCode());
        assertEquals(401, send("GET", TestPaths.LOGIN, TestAuth.basic(username, oldPassword), null).statusCode());
    }

    @Test
    void registration_nameWithSlash_returnsBadRequest() throws Exception {
        HttpResponse<String> response = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Review/Slash\", \"lastName\": \"User\"}");

        assertEquals(400, response.statusCode());
    }

    @Test
    void registration_nameWithColon_returnsBadRequest() throws Exception {
        HttpResponse<String> response = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"Review:Colon\", \"lastName\": \"User\"}");

        assertEquals(400, response.statusCode());
    }

    @Test
    void registration_tooLongName_returnsBadRequestNotServerError() throws Exception {
        HttpResponse<String> response = send("POST", TestPaths.TRAINEES, null,
                "{\"firstName\": \"" + "a".repeat(256) + "\", \"lastName\": \"User\"}");

        assertEquals(400, response.statusCode());
    }

    @Test
    void repeatedTrainers_returnsBadRequest() throws Exception {
        // Checked by the service: its exception goes through the real exception handler
        HttpResponse<String> response = send("PUT", TestPaths.TRAINEES + "/Emily.Johnson/trainers",
                bearer("Emily.Johnson", "Hq5sW1dF6y"), "{\"trainerUsernames\": [\"David.Miller\", \"David.Miller\"]}");

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("must not repeat"), response.body());
    }

    @Test
    void cors_preflightFromAllowedOrigin_isAllowed() throws Exception {
        HttpResponse<String> response = sendFromOrigin("OPTIONS", TestPaths.TRAINEES + "/Emily.Johnson",
                ALLOWED_ORIGIN, "PUT");

        assertEquals(200, response.statusCode());
        assertEquals(ALLOWED_ORIGIN, response.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
        assertTrue(response.headers().firstValue("Access-Control-Allow-Methods").orElse("").contains("PUT"));
    }

    @Test
    void cors_preflightFromAnotherOrigin_isRejected() throws Exception {
        HttpResponse<String> response = sendFromOrigin("OPTIONS", TestPaths.TRAINEES + "/Emily.Johnson",
                "http://other.example", "PUT");

        assertEquals(403, response.statusCode());
        assertTrue(response.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
    }

    @Test
    void cors_requestFromAllowedOrigin_exposesTransactionId() throws Exception {
        HttpResponse<String> response = sendFromOrigin("GET", TestPaths.HEALTH, ALLOWED_ORIGIN, null);

        assertEquals(200, response.statusCode());
        assertEquals(ALLOWED_ORIGIN, response.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
        assertTrue(response.headers().firstValue("Access-Control-Expose-Headers").orElse("").contains("X-Transaction-Id"));
    }

    /** Signs in with the password and returns the Authorization value for the other calls. */
    private String bearer(String username, String password) throws Exception {
        HttpResponse<String> login = send("GET", TestPaths.LOGIN, TestAuth.basic(username, password), null);
        assertEquals(200, login.statusCode(), login.body());
        return "Bearer " + JSON.readTree(login.body()).get("token").asString();
    }

    /** A browser request from a web page of another origin; requestedMethod makes it a preflight request. */
    private HttpResponse<String> sendFromOrigin(String method, String path, String origin, String requestedMethod)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .header("Origin", origin);
        if (requestedMethod != null) {
            request.header("Access-Control-Request-Method", requestedMethod);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Sends a request to the running application; authorization and body may be null. */
    private HttpResponse<String> send(String method, String path, String authorization, String json)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
