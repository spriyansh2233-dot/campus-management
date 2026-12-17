package com.campusresolve.controller;

import com.campusresolve.dto.ComplaintCreateRequest;
import com.campusresolve.dto.RegisterRequest;
import com.campusresolve.repository.CategoryRepository;
import com.campusresolve.repository.ComplaintRepository;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.StudentService;
import jakarta.servlet.Filter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:admin-tests",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AdminWorkflowTest {
    private static final String ADMIN = "admin@campus.test";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String PATH = "/api/complaints";
    private static final String DASHBOARD = PATH + "/dashboard";
    private final String student = UUID.randomUUID() + "@campus.test";

    @Autowired private StudentService students;
    @Autowired private ComplaintService service;
    @Autowired private ComplaintRepository complaints;
    @Autowired private CategoryRepository categories;
    @Autowired private ObjectMapper json;
    private MockMvc mvc;
    private long category;

    @DynamicPropertySource
    static void adminCredentials(DynamicPropertyRegistry registry) {
        registry.add("app.admin.email", () -> ADMIN);
        registry.add("app.admin.password", () -> PASSWORD);
    }

    @BeforeEach
    void setup(@Autowired WebApplicationContext context,
               @Autowired @Qualifier("springSecurityFilterChain") Filter security) {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        complaints.deleteAllInBatch();
        students.register(new RegisterRequest("Student", student, PASSWORD));
        category = categories.findAllByOrderByNameAsc().getFirst().getId();
    }

    @Test
    void directoryLimitsWorkEmailToAdmins() throws Exception {
        createStaff();
        mvc.perform(get("/api/staff").header("Authorization", basic(ADMIN)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[*].email", hasItem("it@campus.test")));
        mvc.perform(get("/api/staff").header("Authorization", basic(student)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[*].email").isEmpty());
        mvc.perform(post("/api/staff").header("Authorization", basic(ADMIN))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Sam\",\"department\":\"IT\",\"email\":\"invalid\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void persistsAssignmentAndResolutionAndPreservesTimestampsOnRetry() throws Exception {
        long id = ticket(category);
        long staffId = createStaff();
        assign(id, staffId).andExpect(status().isOk()).andExpect(jsonPath("$.assignedStaff").value("Sam"))
            .andExpect(jsonPath("$.status").value("PENDING"));
        change(id, "IN_PROGRESS").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        JsonNode resolved = response(change(id, "RESOLVED").andExpect(status().isOk())
            .andExpect(jsonPath("$.resolvedAt").isNotEmpty()));
        JsonNode repeat = response(change(id, "RESOLVED").andExpect(status().isOk()));
        assertThat(repeat.path("resolvedAt")).isEqualTo(resolved.path("resolvedAt"));
        assertThat(repeat.path("updatedAt")).isEqualTo(resolved.path("updatedAt"));
        var saved = complaints.findById(id).orElseThrow();
        assertThat(saved.getAssignedStaff().getId()).isEqualTo(staffId);
        assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(saved.getResolvedAt());
        change(id, "IN_PROGRESS").andExpect(status().isConflict());
        assign(id, createStaff()).andExpect(status().isConflict());
    }

    @Test
    void rejectsSkippedStepsUnassignedWorkAndBackwardsChanges() throws Exception {
        long id = ticket(category);
        change(id, "IN_PROGRESS").andExpect(status().isConflict());
        change(id, "INVALID").andExpect(status().isBadRequest());
        assign(id, createStaff()).andExpect(status().isOk());
        change(id, "RESOLVED").andExpect(status().isConflict());
        change(id, "IN_PROGRESS").andExpect(status().isOk());
        change(id, "PENDING").andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidAndUnknownIds() throws Exception {
        long id = ticket(category);
        assign(id, 0).andExpect(status().isBadRequest());
        assign(-1, 1).andExpect(status().isBadRequest());
        assign(id, Long.MAX_VALUE).andExpect(status().isNotFound());
        assign(Long.MAX_VALUE, createStaff()).andExpect(status().isNotFound());
        change(Long.MAX_VALUE, "RESOLVED").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/assign", "/status"})
    void protectsMutations(String suffix) throws Exception {
        String path = PATH + "/" + ticket(category) + suffix;
        mvc.perform(put(path)).andExpect(status().isUnauthorized());
        mvc.perform(put(path).header("Authorization", basic(student))).andExpect(status().isForbidden());
    }

    @Test
    void protectsDashboardAndHandlesEmptyDatabase() throws Exception {
        mvc.perform(get(DASHBOARD)).andExpect(status().isUnauthorized());
        mvc.perform(get(DASHBOARD).header("Authorization", basic(student))).andExpect(status().isForbidden());
        dashboard().andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.resolutionRatePercent").value(0.0));
    }

    @Test
    void countsMixedStatusesAndFiltersBeforePaging() throws Exception {
        long first = ticket(category);
        long second = ticket(category);
        long otherCategory = categories.findAllByOrderByNameAsc().getLast().getId();
        ticket(otherCategory);
        long staffId = createStaff();
        for (long id : new long[]{first, second}) {
            assign(id, staffId).andExpect(status().isOk());
            change(id, "IN_PROGRESS").andExpect(status().isOk());
        }
        change(first, "RESOLVED").andExpect(status().isOk());
        dashboard().andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.pending").value(1))
            .andExpect(jsonPath("$.inProgress").value(1)).andExpect(jsonPath("$.resolved").value(1))
            .andExpect(jsonPath("$.resolutionRatePercent").value(33.33));
        mvc.perform(get(PATH).param("categoryId", Long.toString(category)).param("size", "1")
            .header("Authorization", basic(ADMIN))).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(second));
        mvc.perform(get(PATH).param("status", "RESOLVED").header("Authorization", basic(ADMIN)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(first));
    }

    @Test
    void staleEntityCannotOverwriteCommittedAssignment() throws Exception {
        long id = ticket(category);
        var stale = complaints.findById(id).orElseThrow();
        assign(id, createStaff()).andExpect(status().isOk());
        stale.setLocation("Old copy");
        assertThatThrownBy(() -> complaints.saveAndFlush(stale))
            .isInstanceOf(OptimisticLockingFailureException.class);
    }

    private long ticket(long categoryId) {
        return service.create(student, new ComplaintCreateRequest(categoryId, "Lab", "No power")).id();
    }

    private long createStaff() throws Exception {
        return response(mvc.perform(post("/api/staff").header("Authorization", basic(ADMIN))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Sam\",\"department\":\"IT\",\"email\":\"it@campus.test\"}"))
            .andExpect(status().isCreated())).path("id").asLong();
    }

    private ResultActions assign(long id, long staffId) throws Exception {
        return mvc.perform(put(PATH + "/" + id + "/assign").header("Authorization", basic(ADMIN))
            .contentType(MediaType.APPLICATION_JSON).content("{\"staffId\":" + staffId + "}"));
    }

    private ResultActions change(long id, String value) throws Exception {
        return mvc.perform(put(PATH + "/" + id + "/status").header("Authorization", basic(ADMIN))
            .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + value + "\"}"));
    }

    private ResultActions dashboard() throws Exception {
        return mvc.perform(get(DASHBOARD).header("Authorization", basic(ADMIN))).andExpect(status().isOk());
    }

    private JsonNode response(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String basic(String email) {
        return "Basic " + Base64.getEncoder().encodeToString((email + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
    }
}
