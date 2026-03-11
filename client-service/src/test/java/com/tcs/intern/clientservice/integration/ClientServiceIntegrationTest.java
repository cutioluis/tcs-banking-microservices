package com.tcs.intern.clientservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcs.intern.clientservice.dto.CreateClientDTO;
import com.tcs.intern.clientservice.dto.CreatePersonDTO;
import com.tcs.intern.clientservice.dto.UpdateClientDTO;
import com.tcs.intern.clientservice.dto.UpdatePersonDTO;
import com.tcs.intern.clientservice.entity.ClientStatus;
import com.tcs.intern.clientservice.entity.Gender;
import com.tcs.intern.clientservice.repository.ClientRepository;
import com.tcs.intern.clientservice.repository.PersonRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integración E2E para el flujo completo de Personas y Clientes.
 * Usa H2 en memoria (perfil "test") y mockea RabbitMQ para no requerir infraestructura.
 *
 * @author TCS Intern
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("ClientService — Integration Tests (E2E)")
class ClientServiceIntegrationTest {

    @Autowired private MockMvc          mockMvc;
    @Autowired private ObjectMapper     objectMapper;
    @Autowired private PersonRepository personRepository;
    @Autowired private ClientRepository clientRepository;

    @MockBean private RabbitTemplate    rabbitTemplate;
    @MockBean private ConnectionFactory connectionFactory;

    // IDs compartidos entre tests ordenados
    private static String createdPersonId;
    private static String createdClientId;

    @BeforeEach
    void cleanUp() {
        clientRepository.deleteAll();
        personRepository.deleteAll();
    }

    // ─── Personas ─────────────────────────────────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("POST /api/v1/persons — creates person and returns 201")
    void createPerson_e2e() throws Exception {
        CreatePersonDTO dto = buildPersonDTO("John", "Doe", "ABC12345");

        MvcResult result = mockMvc.perform(post("/api/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.personId").exists())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.identification").value("ABC12345"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        createdPersonId = objectMapper.readTree(body).get("personId").asText();

        assertThat(personRepository.count()).isEqualTo(1);
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/v1/persons — 409 on duplicate identification")
    void createPerson_duplicateIdentification_e2e() throws Exception {
        personRepository.save(buildPersonEntity("Jane", "Smith", "ABC12345"));

        mockMvc.perform(post("/api/v1/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildPersonDTO("John", "Doe", "ABC12345"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @Order(3)
    @DisplayName("GET /api/v1/persons — returns paginated list")
    void getAllPersons_e2e() throws Exception {
        personRepository.save(buildPersonEntity("Alice", "Wonder", "ALI11111"));
        personRepository.save(buildPersonEntity("Bob",   "Builder", "BOB22222"));

        mockMvc.perform(get("/api/v1/persons").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @Order(4)
    @DisplayName("GET /api/v1/persons/{id} — 404 when not found")
    void getPerson_notFound_e2e() throws Exception {
        mockMvc.perform(get("/api/v1/persons/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @Order(5)
    @DisplayName("PUT /api/v1/persons/{id} — updates person successfully")
    void updatePerson_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person saved =
                personRepository.save(buildPersonEntity("John", "Doe", "UPD12345"));

        UpdatePersonDTO update = UpdatePersonDTO.builder().firstName("Jonathan").build();

        mockMvc.perform(put("/api/v1/persons/{id}", saved.getPersonId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jonathan"));
    }

    @Test
    @Order(6)
    @DisplayName("DELETE /api/v1/persons/{id} — deletes person and returns 204")
    void deletePerson_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person saved =
                personRepository.save(buildPersonEntity("ToDelete", "Person", "DEL99999"));

        mockMvc.perform(delete("/api/v1/persons/{id}", saved.getPersonId()))
                .andExpect(status().isNoContent());

        assertThat(personRepository.findById(saved.getPersonId())).isEmpty();
    }

    // ─── Clientes ─────────────────────────────────────────────────────────────

    @Test
    @Order(7)
    @DisplayName("POST /api/v1/clients — creates client with encrypted password")
    void createClient_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person person =
                personRepository.save(buildPersonEntity("Jane", "Doe", "CLT11111"));

        CreateClientDTO dto = CreateClientDTO.builder()
                .personId(person.getPersonId())
                .password("Passw0rd!")
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientId").exists())
                .andExpect(jsonPath("$.clientNumber").exists())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        createdClientId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("clientId").asText();

        // Verificar que el password está encriptado en BD (no en texto plano)
        var client = clientRepository.findById(UUID.fromString(createdClientId)).orElseThrow();
        assertThat(client.getPassword()).startsWith("$2a$");
        assertThat(client.getPassword()).isNotEqualTo("Passw0rd!");
    }

    @Test
    @Order(8)
    @DisplayName("POST /api/v1/clients — 409 when person already has a client")
    void createClient_duplicate_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person person =
                personRepository.save(buildPersonEntity("Dup", "Person", "DUP11111"));

        CreateClientDTO dto = CreateClientDTO.builder()
                .personId(person.getPersonId()).password("Passw0rd!").build();

        // Primera creación exitosa
        mockMvc.perform(post("/api/v1/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());

        // Segunda creación debe fallar
        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(9)
    @DisplayName("GET /api/v1/clients?status=ACTIVE — filters by status")
    void getAllClients_filterByStatus_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person p1 =
                personRepository.save(buildPersonEntity("Active", "Client", "ACT11111"));
        com.tcs.intern.clientservice.entity.Person p2 =
                personRepository.save(buildPersonEntity("Inactive", "Client", "INA22222"));

        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        CreateClientDTO.builder().personId(p1.getPersonId()).password("Passw0rd!").build())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        CreateClientDTO.builder().personId(p2.getPersonId()).password("Passw0rd!").build())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/clients").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/clients").param("status", "INACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @Order(10)
    @DisplayName("PUT /api/v1/clients/{id} — updates status")
    void updateClient_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person person =
                personRepository.save(buildPersonEntity("Update", "Client", "UPD55555"));

        MvcResult createResult = mockMvc.perform(post("/api/v1/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        CreateClientDTO.builder().personId(person.getPersonId()).password("Passw0rd!").build())))
                .andExpect(status().isCreated())
                .andReturn();

        String clientId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("clientId").asText();

        UpdateClientDTO update = UpdateClientDTO.builder().status(ClientStatus.BLOCKED).build();

        mockMvc.perform(put("/api/v1/clients/{id}", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @Order(11)
    @DisplayName("DELETE /api/v1/clients/{id} — soft delete sets status INACTIVE")
    void deleteClient_softDelete_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person person =
                personRepository.save(buildPersonEntity("SoftDel", "Client", "SDL77777"));

        MvcResult createResult = mockMvc.perform(post("/api/v1/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        CreateClientDTO.builder().personId(person.getPersonId()).password("Passw0rd!").build())))
                .andExpect(status().isCreated())
                .andReturn();

        String clientId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("clientId").asText();

        mockMvc.perform(delete("/api/v1/clients/{id}", clientId))
                .andExpect(status().isNoContent());

        // Verificar soft delete: registro sigue existiendo pero con status INACTIVE
        var client = clientRepository.findById(UUID.fromString(clientId)).orElseThrow();
        assertThat(client.getStatus()).isEqualTo(ClientStatus.INACTIVE);
    }

    @Test
    @Order(12)
    @DisplayName("POST /api/v1/clients — 400 on weak password")
    void createClient_weakPassword_e2e() throws Exception {
        com.tcs.intern.clientservice.entity.Person person =
                personRepository.save(buildPersonEntity("Weak", "Pass", "WKP88888"));

        CreateClientDTO dto = CreateClientDTO.builder()
                .personId(person.getPersonId())
                .password("weakpassword") // sin mayúscula, número ni carácter especial
                .build();

        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private CreatePersonDTO buildPersonDTO(String first, String last, String id) {
        return CreatePersonDTO.builder()
                .firstName(first).lastName(last).gender(Gender.MALE)
                .age(30).identification(id)
                .address("Test Street 123").phone("+1 555-0100")
                .build();
    }

    private com.tcs.intern.clientservice.entity.Person buildPersonEntity(
            String first, String last, String id) {
        return com.tcs.intern.clientservice.entity.Person.builder()
                .firstName(first).lastName(last).gender(Gender.MALE)
                .age(30).identification(id)
                .address("Test Street 123").phone("+1 555-0100")
                .build();
    }
}
