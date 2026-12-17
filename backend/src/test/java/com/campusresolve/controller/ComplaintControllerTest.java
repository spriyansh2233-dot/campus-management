package com.campusresolve.controller;

import com.campusresolve.entity.Complaint;
import com.campusresolve.repository.CategoryRepository;
import com.campusresolve.repository.ComplaintRepository;
import com.campusresolve.repository.UserRepository;
import jakarta.servlet.Filter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:complaint-tests",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ComplaintControllerTest {
    private static final String PATH = "/api/complaints";
    private static final String ADMIN = "admin@campus.test";
    private static final String PASSWORD = UUID.randomUUID().toString();

    @Autowired private ComplaintRepository complaints;
    @Autowired private CategoryRepository categories;
    @Autowired private UserRepository users;
    @Autowired private ObjectMapper json;

    private MockMvc mvc;
    private long categoryId;
    private String owner;

    @DynamicPropertySource
    static void configureAdmin(DynamicPropertyRegistry properties) {
        properties.add("app.admin.email", () -> ADMIN);
        properties.add("app.admin.password", () -> PASSWORD);
    }

    @BeforeEach
    void setup(@Autowired WebApplicationContext context,
               @Autowired @Qualifier("springSecurityFilterChain") Filter security) throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        categoryId = categories.findAllByOrderByNameAsc().getFirst().getId();
        owner = registerStudent();
    }

    @Test
    void storesAuthenticatedOwnerAndReturnsPublicPendingTicket() throws Exception {
        JsonNode ticket = createTicket();
        long id = ticket.path("id").asLong();
        Complaint stored = complaints.findById(id).orElseThrow();
        assertThat(stored.getStudent().getId()).isEqualTo(users.findByEmailIgnoreCase(owner).orElseThrow().getId());
        assertThat(stored.getCategory().getId()).isEqualTo(categoryId);
        assertThat(stored.getTicketCode()).isEqualTo(ticket.path("ticketCode").asString());
        assertThat(stored.getTicketCode()).matches("CMP-[0-9]{4}-[0-9]{6,}");
        assertThat(stored.getStatus().name()).isEqualTo("PENDING");
        assertThat(stored.getCreatedAt()).isNotNull();
        assertThat(stored.getUpdatedAt()).isAfterOrEqualTo(stored.getCreatedAt());
        assertThat(stored.getAssignedStaff()).isNull();
        assertThat(stored.getResolvedAt()).isNull();
    }

    @Test
    void returnsSeededCategories() throws Exception {
        mvc.perform(get("/api/categories").header("Authorization", basic(owner)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", hasItem("Wi-Fi")))
            .andExpect(jsonPath("$[0].id").value(categoryId));
    }

    @Test
    void missingCategoryAndComplaintReturn404() throws Exception {
        long before = complaints.count();
        submit(owner, Map.of("categoryId", Long.MAX_VALUE, "location", "Lab", "description", "No power"))
            .andExpect(status().isNotFound());
        assertThat(complaints.count()).isEqualTo(before);
        read(owner, PATH + "/" + Long.MAX_VALUE).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"description", "location", "categoryId"})
    void rejectsMissingCategoryOrBlankText(String field) throws Exception {
        var body = new java.util.HashMap<String, Object>();
        body.put("location", "Lab");
        body.put("description", "No power");
        body.put("categoryId", categoryId);
        body.put(field, field.equals("categoryId") ? null : "   ");
        submit(owner, body).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.startsWith(field)));
    }

    @Test
    void limitsCreationToStudents() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
        submit(ADMIN, Map.of("categoryId", categoryId, "location", "Hall", "description", "Broken fan"))
            .andExpect(status().isForbidden());
    }

    @Test
    void protectsDetailsAndBothLists() throws Exception {
        long id = createTicket().path("id").asLong();
        String other = registerStudent();
        read(owner, PATH + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        read(other, PATH + "/" + id).andExpect(status().isForbidden());
        read(other, PATH + "/my").andExpect(status().isOk()).andExpect(content().json("[]"));
        read(owner, PATH).andExpect(status().isForbidden());
        read(ADMIN, PATH + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        read(ADMIN, PATH).andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem((int) id)));
    }

    @Test
    void generatesDistinctTicketsAndPagesNewestFirst() throws Exception {
        JsonNode first = createTicket();
        JsonNode second = createTicket();
        assertThat(second.path("id")).isNotEqualTo(first.path("id"));
        assertThat(second.path("ticketCode")).isNotEqualTo(first.path("ticketCode"));
        read(owner, PATH + "/my").andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].ticketCode").value(second.path("ticketCode").asString()));
        read(owner, PATH + "/my?page=1&size=1").andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].ticketCode").value(first.path("ticketCode").asString()));
        read(owner, PATH + "/my?size=101").andExpect(status().isBadRequest());
        read(owner, PATH + "/my?page=-1").andExpect(status().isBadRequest());
    }

    private JsonNode createTicket() throws Exception {
        var result = submit(owner, Map.of("categoryId", categoryId, "location", " Lab 204 ",
            "description", " No power ", "studentId", -1, "status", "RESOLVED"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.location").value("Lab 204"))
            .andExpect(jsonPath("$.description").value("No power"))
            .andExpect(jsonPath("$.createdAt").isNotEmpty())
            .andExpect(jsonPath("$.updatedAt").isNotEmpty())
            .andExpect(jsonPath("$.student").doesNotExist())
            .andExpect(jsonPath("$..passwordHash").isEmpty())
            .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private String registerStudent() throws Exception {
        String email = UUID.randomUUID() + "@campus.test";
        mvc.perform(post("/api/students/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("name", "Test Student", "email", email, "password", PASSWORD))))
            .andExpect(status().isCreated());
        return email;
    }

    private ResultActions submit(String email, Map<String, Object> body) throws Exception {
        return mvc.perform(post(PATH).header("Authorization", basic(email))
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private ResultActions read(String email, String path) throws Exception {
        return mvc.perform(get(path).header("Authorization", basic(email)));
    }

    private String basic(String email) {
        return "Basic " + Base64.getEncoder().encodeToString((email + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
    }
}
