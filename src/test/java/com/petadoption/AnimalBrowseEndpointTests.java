package com.petadoption;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnimalBrowseEndpointTests {
    private static final String ANIMALS = "/api/animals";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long availableId;
    private long onHoldId;

    @BeforeEach
    void addAnimals() {
        availableId = insertAnimal("Luna", "AVAILABLE");
        onHoldId = insertAnimal("Pati", "ON_HOLD");
    }

    @Test
    void staffCanListAnimalsAcrossStatuses() throws Exception {
        mockMvc.perform(get(ANIMALS).with(httpBasic("staff", "staff")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", hasItem("Luna")))
            .andExpect(jsonPath("$[*].name", hasItem("Pati")));
    }

    @Test
    void staffCanFilterByStatus() throws Exception {
        mockMvc.perform(get(ANIMALS).param("status", "ON_HOLD")
                .with(httpBasic("staff", "staff")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", hasItem("Pati")))
            .andExpect(jsonPath("$[*].name", not(hasItem("Luna"))));
    }

    @Test
    void applicantCanListAndReadAvailableAnimals() throws Exception {
        mockMvc.perform(get(ANIMALS).with(httpBasic("applicant", "applicant")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].name", hasItem("Luna")))
            .andExpect(jsonPath("$[*].name", not(hasItem("Pati"))));

        mockMvc.perform(get(ANIMALS + "/{id}", availableId)
                .with(httpBasic("applicant", "applicant")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Luna"))
            .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void applicantCannotRevealAnOnHoldAnimalThroughExplicitFilter() throws Exception {
        mockMvc.perform(get(ANIMALS).param("status", "ON_HOLD")
                .with(httpBasic("applicant", "applicant")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void applicantCannotRevealAnOnHoldAnimalById() throws Exception {
        mockMvc.perform(get(ANIMALS + "/{id}", onHoldId)
                .with(httpBasic("applicant", "applicant")))
            .andExpect(status().isNotFound());
    }

    @Test
    void unknownAnimalReturnsNotFoundForStaff() throws Exception {
        mockMvc.perform(get(ANIMALS + "/{id}", Long.MAX_VALUE)
                .with(httpBasic("staff", "staff")))
            .andExpect(status().isNotFound());
    }

    @Test
    void invalidStatusReturnsBadRequest() throws Exception {
        mockMvc.perform(get(ANIMALS).param("status", "UNKNOWN")
                .with(httpBasic("staff", "staff")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void managerCanReadAnOnHoldAnimal() throws Exception {
        mockMvc.perform(get(ANIMALS + "/{id}", onHoldId).with(httpBasic("manager", "manager")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Pati"))
            .andExpect(jsonPath("$.status").value("ON_HOLD"));
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get(ANIMALS)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ANIMALS + "/{id}", availableId)).andExpect(status().isUnauthorized());
    }

    private long insertAnimal(String name, String status) {
        jdbcTemplate.update("INSERT INTO pet (name, species, status) VALUES (?, ?, ?)", name, "CAT", status);
        return jdbcTemplate.queryForObject("SELECT id FROM pet WHERE name = ?", Long.class, name);
    }
}
