package com.inloader.config.contract;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.repository.ParameterRepository;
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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ParameterControllerContractTest {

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
    private ParameterRepository parameterRepository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        parameterRepository.deleteAll();
    }

    @Test
    void shouldCreateParameter() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "parameterCode": "DRIVER_AGE",
                    "displayName": "Driver Age",
                    "dataType": "NUMERIC"
                }
                """)
        .when()
            .post("/api/v1/parameters")
        .then()
            .statusCode(201)
            .body("parameterCode", equalTo("DRIVER_AGE"))
            .body("displayName", equalTo("Driver Age"))
            .body("dataType", equalTo("NUMERIC"))
            .body("id", notNullValue());
    }

    @Test
    void shouldRejectDuplicateParameterCode() {
        createParameter("DUP_PARAM", "First", "TEXT");

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "parameterCode": "DUP_PARAM",
                    "displayName": "Second",
                    "dataType": "TEXT"
                }
                """)
        .when()
            .post("/api/v1/parameters")
        .then()
            .statusCode(409);
    }

    @Test
    void shouldListParametersWithDataTypeFilter() {
        createParameter("NUM_1", "Numeric 1", "NUMERIC");
        createParameter("TEXT_1", "Text 1", "TEXT");
        createParameter("NUM_2", "Numeric 2", "NUMERIC");

        given()
            .queryParam("dataType", "NUMERIC")
        .when()
            .get("/api/v1/parameters")
        .then()
            .statusCode(200)
            .body("content", hasSize(2));
    }

    @Test
    void shouldGetParameterById() {
        Parameter param = createParameter("GET_TEST", "Get Test", "BOOLEAN");

        given()
        .when()
            .get("/api/v1/parameters/{id}", param.getId())
        .then()
            .statusCode(200)
            .body("parameterCode", equalTo("GET_TEST"))
            .body("dataType", equalTo("BOOLEAN"));
    }

    @Test
    void shouldUpdateParameter() {
        Parameter param = createParameter("UPD_TEST", "Original", "TEXT");

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "parameterCode": "UPD_TEST",
                    "displayName": "Updated Name",
                    "dataType": "TEXT"
                }
                """)
        .when()
            .put("/api/v1/parameters/{id}", param.getId())
        .then()
            .statusCode(200)
            .body("displayName", equalTo("Updated Name"));
    }

    @Test
    void shouldReturn404ForNonExistentParameter() {
        given()
        .when()
            .get("/api/v1/parameters/{id}", 99999)
        .then()
            .statusCode(404);
    }

    private Parameter createParameter(String code, String displayName, String dataType) {
        Parameter param = new Parameter();
        param.setParameterCode(code);
        param.setDisplayName(displayName);
        param.setDataType(dataType);
        param.setCreatedBy("test");
        param.setUpdatedBy("test");
        return parameterRepository.save(param);
    }
}
