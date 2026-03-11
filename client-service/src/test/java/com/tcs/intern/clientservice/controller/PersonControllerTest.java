package com.tcs.intern.clientservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcs.intern.clientservice.config.SecurityConfig;
import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.exception.EntityNotFoundException;
import com.tcs.intern.clientservice.exception.GlobalExceptionHandler;
import com.tcs.intern.clientservice.service.contract.IPersonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PersonController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
@DisplayName("PersonController — Unit Tests")
class PersonControllerTest {

    @Autowired private MockMvc       mockMvc;
    @Autowired private ObjectMapper  objectMapper;

    @MockBean private IPersonService personService;

    private UUID          personId;
    private PersonDTO     personDTO;
    private CreatePersonDTO createDTO;

    @BeforeEach
    void setUp() {
        personId = UUID.randomUUID();

        personDTO = PersonDTO.builder()
                .personId(personId)
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();

        createDTO = CreatePersonDTO.builder()
                .firstName("John")
                .lastName("Doe")
                .gender(Gender.MALE)
                .age(30)
                .identification("ABC12345")
                .address("Main Street 123")
                .phone("+1 555-0100")
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/persons — 201 CREATED")
    void createPerson_returns201() throws Exception {
        when(personService.createPerson(any(CreatePersonDTO.class))).thenReturn(personDTO);

        mockMvc.perform(post("/api/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.personId").value(personId.toString()))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.identification").value("ABC12345"));
    }

    @Test
    @DisplayName("POST /api/v1/persons — 400 BAD REQUEST on invalid body")
    void createPerson_invalidBody_returns400() throws Exception {
        CreatePersonDTO invalid = CreatePersonDTO.builder().firstName("").build();

        mockMvc.perform(post("/api/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/persons — 200 OK with page")
    void getAllPersons_returns200() throws Exception {
        var page = new PageImpl<>(List.of(personDTO), PageRequest.of(0, 10), 1);
        when(personService.getAllPersons(any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/persons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("John"));
    }

    @Test
    @DisplayName("GET /api/v1/persons/{id} — 200 OK when found")
    void getPerson_found_returns200() throws Exception {
        when(personService.getPerson(personId)).thenReturn(personDTO);

        mockMvc.perform(get("/api/v1/persons/{id}", personId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personId").value(personId.toString()));
    }

    @Test
    @DisplayName("GET /api/v1/persons/{id} — 404 when not found")
    void getPerson_notFound_returns404() throws Exception {
        when(personService.getPerson(personId))
                .thenThrow(new EntityNotFoundException("Person not found: " + personId));

        mockMvc.perform(get("/api/v1/persons/{id}", personId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("PUT /api/v1/persons/{id} — 200 OK when updated")
    void updatePerson_returns200() throws Exception {
        UpdatePersonDTO updateDTO = UpdatePersonDTO.builder().firstName("Jane").build();
        when(personService.updatePerson(eq(personId), any(UpdatePersonDTO.class))).thenReturn(personDTO);

        mockMvc.perform(put("/api/v1/persons/{id}", personId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personId").value(personId.toString()));
    }

    @Test
    @DisplayName("DELETE /api/v1/persons/{id} — 204 NO CONTENT")
    void deletePerson_returns204() throws Exception {
        doNothing().when(personService).deletePerson(personId);

        mockMvc.perform(delete("/api/v1/persons/{id}", personId))
                .andExpect(status().isNoContent());

        verify(personService).deletePerson(personId);
    }

    @Test
    @DisplayName("DELETE /api/v1/persons/{id} — 404 when not found")
    void deletePerson_notFound_returns404() throws Exception {
        doThrow(new EntityNotFoundException("Person not found: " + personId))
                .when(personService).deletePerson(personId);

        mockMvc.perform(delete("/api/v1/persons/{id}", personId))
                .andExpect(status().isNotFound());
    }
}
