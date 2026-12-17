package com.campusresolve.controller;

import com.campusresolve.entity.AppUser;
import com.campusresolve.entity.Role;
import com.campusresolve.repository.CategoryRepository;
import com.campusresolve.repository.UserRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:campusresolve-security",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AuthenticationTest {
    private static final String ADMIN_EMAIL = "admin@campus.test";
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();
    private static final String STUDENT_PASSWORD = UUID.randomUUID().toString();
    private static final String REGISTER = "/api/students/register";
    private static final String PROFILE = "/api/auth/me";
    private static final String COMPLAINTS = "/api/complaints";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    @MockitoSpyBean
    private UserRepository users;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private PasswordEncoder passwords;

    @DynamicPropertySource
    static void seedAdmin(DynamicPropertyRegistry properties) {
        properties.add("app.admin.email", () -> ADMIN_EMAIL);
        properties.add("app.admin.password", () -> ADMIN_PASSWORD);
    }

    @Test
    void publiclyRegistersAsStudentAndStoresOnlyABcryptHash() throws Exception {
        String email = newEmail();
        var response = register(email.toUpperCase(Locale.ROOT));

        assertThat(response.statusCode()).isEqualTo(201);
        assertProfile(response, email, "STUDENT");
        AppUser stored = users.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(stored.getRole()).isEqualTo(Role.STUDENT);
        assertThat(stored.getPasswordHash()).startsWith("$2").isNotEqualTo(STUDENT_PASSWORD);
        assertThat(passwords.matches(STUDENT_PASSWORD, stored.getPasswordHash())).isTrue();
    }

    @Test
    void rejectsCaseInsensitiveDuplicateAndAdminEmail() throws Exception {
        String email = newEmail();
        assertThat(register(email).statusCode()).isEqualTo(201);
        assertConflict(register(email.toUpperCase(Locale.ROOT)));
        assertConflict(register(ADMIN_EMAIL));
    }

    @Test
    void mapsDatabaseDuplicateToConflictWhenThePrecheckMissesIt() throws Exception {
        String email = newEmail();
        assertThat(register(email).statusCode()).isEqualTo(201);
        doReturn(false).when(users).existsByEmailIgnoreCase(email);

        assertConflict(register(email));
    }

    @Test
    void rejectsInvalidEmailWithFieldError() throws Exception {
        assertInvalidField(register("invalid-email"), "email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "email", "password"})
    void rejectsBlankRequiredFields(String field) throws Exception {
        var input = new HashMap<>(Map.of(
            "name", "Demo Student", "email", newEmail(), "password", STUDENT_PASSWORD));
        input.put(field, " ");
        var response = send("POST", REGISTER, null, json.writeValueAsString(input));
        assertInvalidField(response, field);
    }

    @Test
    void rejectsOverlongUtf8PasswordsForRegistrationAndAuthentication() throws Exception {
        String email = newEmail();
        String password = "é".repeat(36);
        var overlongRegistration = send("POST", REGISTER, null, json.writeValueAsString(Map.of(
            "name", "Demo Student", "email", email, "password", password + "a")));
        assertThat(overlongRegistration.statusCode()).isEqualTo(400);
        assertThat(json.readTree(overlongRegistration.body()).path("detail").asString())
            .contains("72 UTF-8 bytes");
        assertThat(send("POST", REGISTER, null, json.writeValueAsString(Map.of(
            "name", "Demo Student", "email", email, "password", password))).statusCode()).isEqualTo(201);
        assertThat(send("GET", PROFILE, basic(email, password), null).statusCode()).isEqualTo(200);
        assertThat(send("GET", PROFILE, basic(email, password + "a"), null).statusCode()).isEqualTo(401);
    }

    @Test
    void authenticatesStudentPerRequestWithoutStartingASession() throws Exception {
        String email = newEmail();
        assertThat(register(email).statusCode()).isEqualTo(201);

        var profile = send("GET", PROFILE, studentAuth(email), null);
        assertThat(profile.statusCode()).isEqualTo(200);
        assertProfile(profile, email, "STUDENT");
        assertThat(profile.headers().firstValue("Set-Cookie")).isEmpty();
        assertThat(send("GET", PROFILE, null, null).statusCode()).isEqualTo(401);
    }

    @Test
    void rejectsWrongPasswordAndUnknownEmail() throws Exception {
        String email = newEmail();
        assertThat(register(email).statusCode()).isEqualTo(201);

        assertThat(send("GET", PROFILE, basic(email, UUID.randomUUID().toString()), null).statusCode())
            .isEqualTo(401);
        assertThat(send("GET", PROFILE, studentAuth(newEmail()), null).statusCode()).isEqualTo(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {PROFILE, COMPLAINTS + "/my", COMPLAINTS + "/dashboard"})
    void rejectsAnonymousProtectedRequests(String path) throws Exception {
        var response = send("GET", path, null, null);
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(
            header -> assertThat(header).startsWith("Basic"));
    }

    @Test
    void healthRemainsPublicAndCorsAllowsTheDevelopmentOrigin() throws Exception {
        assertThat(send("GET", "/api/health", null, null).statusCode()).isEqualTo(200);

        var preflight = request(PROFILE)
            .header("Origin", "http://localhost:5173")
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "Authorization")
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
            .build();
        var response = client.send(preflight, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin"))
            .contains("http://localhost:5173");
    }

    @Test
    void enforcesStudentOwnerAndAdminRulesOnComplaintRoutes() throws Exception {
        String ownerEmail = newEmail();
        String otherEmail = newEmail();
        assertThat(register(ownerEmail).statusCode()).isEqualTo(201);
        assertThat(register(otherEmail).statusCode()).isEqualTo(201);
        String owner = studentAuth(ownerEmail);
        String other = studentAuth(otherEmail);
        String admin = basic(ADMIN_EMAIL, ADMIN_PASSWORD);

        var adminProfile = send("GET", PROFILE, admin, null);
        assertThat(adminProfile.statusCode()).isEqualTo(200);
        assertProfile(adminProfile, ADMIN_EMAIL, "ADMIN");

        long categoryId = categories.findAllByOrderByNameAsc().getFirst().getId();
        String input = json.writeValueAsString(Map.of(
            "categoryId", categoryId, "location", "Lab 204", "description", "Wi-Fi issue"));
        assertThat(send("POST", COMPLAINTS, null, input).statusCode()).isEqualTo(401);
        assertThat(send("POST", COMPLAINTS, admin, input).statusCode()).isEqualTo(403);
        var created = send("POST", COMPLAINTS, owner, input);
        assertThat(created.statusCode()).isEqualTo(201);
        String detail = COMPLAINTS + "/" + json.readTree(created.body()).path("id").asLong();

        assertThat(send("GET", detail, owner, null).statusCode()).isEqualTo(200);
        assertThat(send("GET", detail, other, null).statusCode()).isEqualTo(403);
        assertThat(send("GET", detail, admin, null).statusCode()).isEqualTo(200);
        var otherComplaints = send("GET", COMPLAINTS + "/my", other, null);
        assertThat(otherComplaints.statusCode()).isEqualTo(200);
        assertThat(json.readTree(otherComplaints.body()).size()).isZero();

        assertThat(send("GET", COMPLAINTS, owner, null).statusCode()).isEqualTo(403);
        assertThat(send("GET", COMPLAINTS + "/dashboard", owner, null).statusCode()).isEqualTo(403);
        assertThat(send("GET", COMPLAINTS + "/dashboard", admin, null).statusCode()).isEqualTo(200);
        assertThat(send("PUT", detail + "/assign", owner, "{\"staffId\":1}").statusCode()).isEqualTo(403);
        String status = "{\"status\":\"IN_PROGRESS\"}";
        assertThat(send("PUT", detail + "/status", owner, status).statusCode()).isEqualTo(403);

        var staff = send("POST", "/api/staff", admin, "{\"name\":\"Demo Staff\",\"department\":\"IT\"}");
        assertThat(staff.statusCode()).isEqualTo(201);
        long staffId = json.readTree(staff.body()).path("id").asLong();
        assertThat(send("PUT", detail + "/assign", admin, "{\"staffId\":" + staffId + "}").statusCode())
            .isEqualTo(200);
        assertThat(send("PUT", detail + "/status", admin, status).statusCode()).isEqualTo(200);
    }

    private void assertProfile(HttpResponse<String> response, String email, String role) throws Exception {
        JsonNode profile = json.readTree(response.body());
        assertThat(profile.size()).isEqualTo(4);
        assertThat(profile.path("id").asLong()).isPositive();
        assertThat(profile.path("name").asString()).isNotBlank();
        assertThat(profile.path("email").asString()).isEqualTo(email);
        assertThat(profile.path("role").asString()).isEqualTo(role);
    }

    private void assertConflict(HttpResponse<String> response) throws Exception {
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(json.readTree(response.body()).path("detail").asString())
            .isEqualTo("Email is already registered");
    }

    private void assertInvalidField(HttpResponse<String> response, String field) throws Exception {
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(json.readTree(response.body()).path("error").asString()).startsWith(field + ":");
    }

    private HttpResponse<String> register(String email) throws Exception {
        return send("POST", REGISTER, null, json.writeValueAsString(Map.of(
            "name", "Demo Student", "email", email, "password", STUDENT_PASSWORD, "role", "ADMIN")));
    }

    private HttpResponse<String> send(String method, String path, String auth, String input) throws Exception {
        HttpRequest.Builder request = request(path);
        if (auth != null) {
            request.header("Authorization", auth);
        }
        if (input != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, input == null
            ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(input));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .timeout(Duration.ofSeconds(10));
    }

    private static String newEmail() {
        return UUID.randomUUID() + "@campus.test";
    }

    private static String studentAuth(String email) {
        return basic(email, STUDENT_PASSWORD);
    }

    private static String basic(String email, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((email + ":" + password).getBytes(StandardCharsets.UTF_8));
    }
}
