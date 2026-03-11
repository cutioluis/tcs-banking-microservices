package com.tcs.intern.clientservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcs.intern.clientservice.config.SecurityConfig;
import com.tcs.intern.clientservice.dto.ClientDTO;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.PersonDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.entity.ClientStatus;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.exception.EntityNotFoundException;
import com.tcs.intern.clientservice.exception.GlobalExceptionHandler;
import com.tcs.intern.clientservice.service.contract.IClientService;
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

@WebMvcTest(ClientController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
@DisplayName("ClientController — Unit Tests")
class ClientControllerTest {

    @Autowired private MockMvc      mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private IClientService clientService;

    private UUID          clientId;
    private UUID          personId;
    private ClientDTO     clientDTO;
    private CreateClientDTO createDTO;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        personId = UUID.randomUUID();

        PersonDTO personDTO = PersonDTO.builder()
                .personId(personId)
                .firstName("Jane")
                .lastName("Doe")
                .gender(Gender.FEMALE)
                .age(28)
                .identification("XYZ12345")
                .address("Second Avenue 456")
                .phone("+1 555-0200")
                .build();

        clientDTO = ClientDTO.builder()
                .clientId(clientId)
                .personId(personId)
                .clientNumber("CLI-00000001")
                .status(ClientStatus.ACTIVE)
                .person(personDTO)
                .build();

        createDTO = CreateClientDTO.builder()
                .personId(personId)
                .password("Passw0rd!")
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/clients — 201 CREATED")
    void createClient_returns201() throws Exception {
        when(clientService.createClient(any(CreateClientDTO.class))).thenReturn(clientDTO);

        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientId").value(clientId.toString()))
                .andExpect(jsonPath("$.clientNumber").value("CLI-00000001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("POST /api/v1/clients — password is NOT present in response")
    void createClient_passwordNotInResponse() throws Exception {
        when(clientService.createClient(any(CreateClientDTO.class))).thenReturn(clientDTO);

        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/clients — 400 on invalid body (missing personId)")
    void createClient_invalidBody_returns400() throws Exception {
        CreateClientDTO invalid = CreateClientDTO.builder()
                .password("Passw0rd!")
                .build(); // missing personId

        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/clients — 200 OK with page")
    void getAllClients_returns200() throws Exception {
        var page = new PageImpl<>(List.of(clientDTO), PageRequest.of(0, 10), 1);
        when(clientService.getAllClients(any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].clientNumber").value("CLI-00000001"));
    }

    @Test
    @DisplayName("GET /api/v1/clients — 400 on invalid status value")
    void getAllClients_invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/clients").param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("INVALID_STATUS")));
    }

    @Test
    @DisplayName("GET /api/v1/clients — filters by status param")
    void getAllClients_withStatusFilter() throws Exception {
        var page = new PageImpl<>(List.of(clientDTO), PageRequest.of(0, 10), 1);
        when(clientService.getAllClients(eq(ClientStatus.ACTIVE), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/clients").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));
    }

    @Test
    @DisplayName("GET /api/v1/clients/{id} — 200 OK when found")
    void getClient_found_returns200() throws Exception {
        when(clientService.getClient(clientId)).thenReturn(clientDTO);

        mockMvc.perform(get("/api/v1/clients/{id}", clientId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(clientId.toString()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("GET /api/v1/clients/{id} — 404 when not found")
    void getClient_notFound_returns404() throws Exception {
        when(clientService.getClient(clientId))
                .thenThrow(new EntityNotFoundException("Client not found: " + clientId));

        mockMvc.perform(get("/api/v1/clients/{id}", clientId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("PUT /api/v1/clients/{id} — 200 OK when updated")
    void updateClient_returns200() throws Exception {
        UpdateClientDTO updateDTO = UpdateClientDTO.builder().status(ClientStatus.BLOCKED).build();
        when(clientService.updateClient(eq(clientId), any(UpdateClientDTO.class))).thenReturn(clientDTO);

        mockMvc.perform(put("/api/v1/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("DELETE /api/v1/clients/{id} — 204 NO CONTENT (soft delete)")
    void deleteClient_returns204() throws Exception {
        doNothing().when(clientService).deleteClient(clientId);

        mockMvc.perform(delete("/api/v1/clients/{id}", clientId))
                .andExpect(status().isNoContent());

        verify(clientService).deleteClient(clientId);
    }

    @Test
    @DisplayName("DELETE /api/v1/clients/{id} — 404 when not found")
    void deleteClient_notFound_returns404() throws Exception {
        doThrow(new EntityNotFoundException("Client not found: " + clientId))
                .when(clientService).deleteClient(clientId);

        mockMvc.perform(delete("/api/v1/clients/{id}", clientId))
                .andExpect(status().isNotFound());
    }
}
