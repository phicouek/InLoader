package com.inloader.config.integration;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.repository.PartnerRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class PartnerControllerIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("inloader_config_test")
            .withUsername("inloader")
            .withPassword("inloader");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> "http://localhost:8180/realms/inloader");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private PartnerRepository partnerRepository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        partnerRepository.deleteAll();
    }

    @Test
    void shouldCreatePartner() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "partnerCode": "PARTNER-001",
                    "name": "Test Partner"
                }
                """)
        .when()
            .post("/api/v1/partners")
        .then()
            .statusCode(201)
            .body("partnerCode", equalTo("PARTNER-001"))
            .body("name", equalTo("Test Partner"))
            .body("active", equalTo(true))
            .body("id", notNullValue());
    }

    @Test
    void shouldRejectDuplicatePartnerCode() {
        createPartner("DUPLICATE", "First Partner");

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "partnerCode": "DUPLICATE",
                    "name": "Second Partner"
                }
                """)
        .when()
            .post("/api/v1/partners")
        .then()
            .statusCode(409);
    }

    @Test
    void shouldListPartners() {
        createPartner("P1", "Partner 1");
        createPartner("P2", "Partner 2");

        given()
        .when()
            .get("/api/v1/partners")
        .then()
            .statusCode(200)
            .body("content", hasSize(2))
            .body("totalElements", equalTo(2));
    }

    @Test
    void shouldFilterByActive() {
        Partner active = createPartner("ACTIVE", "Active Partner");
        Partner inactive = createPartner("INACTIVE", "Inactive Partner");
        inactive.setActive(false);
        inactive.setUpdatedBy("test");
        partnerRepository.save(inactive);

        given()
            .queryParam("active", true)
        .when()
            .get("/api/v1/partners")
        .then()
            .statusCode(200)
            .body("content", hasSize(1))
            .body("content[0].partnerCode", equalTo("ACTIVE"));
    }

    @Test
    void shouldGetPartnerById() {
        Partner partner = createPartner("GET-TEST", "Get Test Partner");

        given()
        .when()
            .get("/api/v1/partners/{id}", partner.getId())
        .then()
            .statusCode(200)
            .body("partnerCode", equalTo("GET-TEST"))
            .body("name", equalTo("Get Test Partner"));
    }

    @Test
    void shouldReturn404ForNonExistentPartner() {
        given()
        .when()
            .get("/api/v1/partners/{id}", 99999)
        .then()
            .statusCode(404);
    }

    @Test
    void shouldUpdatePartner() {
        Partner partner = createPartner("UPDATE-TEST", "Original Name");

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "partnerCode": "UPDATE-TEST",
                    "name": "Updated Name",
                    "active": false
                }
                """)
        .when()
            .put("/api/v1/partners/{id}", partner.getId())
        .then()
            .statusCode(200)
            .body("name", equalTo("Updated Name"))
            .body("active", equalTo(false));
    }

    private Partner createPartner(String code, String name) {
        Partner partner = new Partner();
        partner.setPartnerCode(code);
        partner.setName(name);
        partner.setActive(true);
        partner.setCreatedBy("test");
        partner.setUpdatedBy("test");
        return partnerRepository.save(partner);
    }
}
