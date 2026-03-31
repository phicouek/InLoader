package com.inloader.config.contract;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.model.ProductParameter;
import com.inloader.config.domain.repository.ParameterRepository;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductParameterRepository;
import com.inloader.config.domain.repository.ProductRepository;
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
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class OutcomeContractTest {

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
    private ProductRepository productRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    @Autowired
    private ParameterRepository parameterRepository;

    @Autowired
    private ProductParameterRepository productParameterRepository;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        productParameterRepository.deleteAll();
        productRepository.deleteAll();
        parameterRepository.deleteAll();
        partnerRepository.deleteAll();

        Partner partner = new Partner();
        partner.setPartnerCode("OUTCOME-PARTNER");
        partner.setName("Outcome Test Partner");
        partner.setActive(true);
        partner.setCreatedBy("test");
        partner.setUpdatedBy("test");
        partner = partnerRepository.save(partner);

        testProduct = new Product();
        testProduct.setProductCode("OUTCOME-PRODUCT");
        testProduct.setName("Outcome Test Product");
        testProduct.setActive(true);
        testProduct.setPartner(partner);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);
    }

    @Test
    void shouldCreateRuleWithFlatOutcome() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Flat Surcharge Rule",
                    "priority": 1,
                    "active": true,
                    "outcome": {
                        "outcomeType": "FLAT",
                        "value": 50.00
                    }
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("outcome", notNullValue())
            .body("outcome.outcomeType", equalTo("FLAT"))
            .body("outcome.value", equalTo(50.00f));
    }

    @Test
    void shouldCreateRuleWithPercentageOutcome() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Percentage Rule",
                    "priority": 2,
                    "active": true,
                    "outcome": {
                        "outcomeType": "PERCENTAGE",
                        "value": 15.5
                    }
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("outcome.outcomeType", equalTo("PERCENTAGE"))
            .body("outcome.value", equalTo(15.5f));
    }

    @Test
    void shouldCreateRuleWithEliminationOutcome() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Elimination Rule",
                    "priority": 3,
                    "active": true,
                    "outcome": {
                        "outcomeType": "ELIMINATION"
                    }
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("outcome.outcomeType", equalTo("ELIMINATION"))
            .body("outcome.value", nullValue());
    }

    @Test
    void shouldIncludeOutcomeInRuleDetail() {
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Detail Outcome Rule",
                    "priority": 1,
                    "active": true,
                    "outcome": {
                        "outcomeType": "FLAT",
                        "value": 25.00
                    }
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .extract().path("id");

        given()
        .when()
            .get("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("outcome.outcomeType", equalTo("FLAT"))
            .body("outcome.value", equalTo(25.00f));
    }
}
