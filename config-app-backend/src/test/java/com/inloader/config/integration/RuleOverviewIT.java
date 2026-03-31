package com.inloader.config.integration;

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
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class RuleOverviewIT {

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
    private Parameter testParameter;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        productParameterRepository.deleteAll();
        productRepository.deleteAll();
        parameterRepository.deleteAll();
        partnerRepository.deleteAll();

        Partner partner = new Partner();
        partner.setPartnerCode("OVERVIEW-PARTNER");
        partner.setName("Overview Partner");
        partner.setActive(true);
        partner.setCreatedBy("test");
        partner.setUpdatedBy("test");
        partner = partnerRepository.save(partner);

        testProduct = new Product();
        testProduct.setProductCode("OVERVIEW-PRODUCT");
        testProduct.setName("Overview Product");
        testProduct.setActive(true);
        testProduct.setPartner(partner);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);

        testParameter = new Parameter();
        testParameter.setParameterCode("OV_AGE");
        testParameter.setDisplayName("Age");
        testParameter.setDataType("NUMERIC");
        testParameter.setCreatedBy("test");
        testParameter.setUpdatedBy("test");
        testParameter = parameterRepository.save(testParameter);

        ProductParameter pp = new ProductParameter();
        pp.setProduct(testProduct);
        pp.setParameter(testParameter);
        pp.setDisplayOrder(0);
        productParameterRepository.save(pp);
    }

    @Test
    void shouldGenerateWarningForMissingOutcome() {
        // Create rule without outcome
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "No Outcome Rule",
                    "priority": 1,
                    "active": true
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201);

        given()
        .when()
            .get("/api/v1/products/{productId}/rules/overview", testProduct.getId())
        .then()
            .statusCode(200)
            .body("warnings", hasSize(greaterThanOrEqualTo(1)))
            .body("rules", notNullValue());
    }

    @Test
    void shouldGenerateWarningForDuplicatePriority() {
        createRule("Rule A", 1, true);
        createRule("Rule B", 1, true);

        given()
        .when()
            .get("/api/v1/products/{productId}/rules/overview", testProduct.getId())
        .then()
            .statusCode(200)
            .body("warnings", hasSize(greaterThanOrEqualTo(1)));
    }

    @Test
    void shouldReturnOverviewWithRuleSummary() {
        createRule("Rule Alpha", 1, true);
        createRule("Rule Beta", 2, true);

        given()
        .when()
            .get("/api/v1/products/{productId}/rules/overview", testProduct.getId())
        .then()
            .statusCode(200)
            .body("totalRules", greaterThanOrEqualTo(2))
            .body("rules", hasSize(greaterThanOrEqualTo(2)));
    }

    private void createRule(String name, int priority, boolean withOutcome) {
        String outcome = withOutcome
                ? ", \"outcome\": { \"outcomeType\": \"FLAT\", \"value\": 10.0 }"
                : "";
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "%s",
                    "priority": %d,
                    "active": true%s
                }
                """.formatted(name, priority, outcome))
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201);
    }
}
