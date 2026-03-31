package com.inloader.config.integration;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductRepository;
import com.inloader.config.domain.repository.RuleVersionRepository;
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
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class RuleVersionIT {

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
    private RuleVersionRepository ruleVersionRepository;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        ruleVersionRepository.deleteAll();
        productRepository.deleteAll();
        partnerRepository.deleteAll();

        Partner partner = new Partner();
        partner.setPartnerCode("VER-PARTNER");
        partner.setName("Version Partner");
        partner.setActive(true);
        partner.setCreatedBy("test");
        partner.setUpdatedBy("test");
        partner = partnerRepository.save(partner);

        testProduct = new Product();
        testProduct.setProductCode("VER-PRODUCT");
        testProduct.setName("Version Product");
        testProduct.setActive(true);
        testProduct.setPartner(partner);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);
    }

    @Test
    void shouldRollbackToTargetVersionAndCreateNewVersionEntry() {
        // Create rule (version 1)
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Original Rule",
                    "priority": 1,
                    "active": true
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("version", equalTo(1))
            .extract().path("id");

        // Update rule (version 2)
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Updated Rule",
                    "priority": 2,
                    "active": true
                }
                """)
        .when()
            .put("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("version", equalTo(2));

        // Rollback to version 1
        given()
            .contentType(ContentType.JSON)
            .body("""
                { "targetVersion": 1 }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules/{ruleId}/rollback", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("name", equalTo("Original Rule"))
            .body("priority", equalTo(1))
            .body("version", greaterThanOrEqualTo(3));
    }

    @Test
    void shouldIncrementVersionCounterOnRollback() {
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                { "name": "V1 Rule", "priority": 1, "active": true }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .extract().path("id");

        // Update twice
        given()
            .contentType(ContentType.JSON)
            .body("""
                { "name": "V2 Rule", "priority": 2, "active": true }
                """)
        .when()
            .put("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200);

        // Rollback
        given()
            .contentType(ContentType.JSON)
            .body("""
                { "targetVersion": 1 }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules/{ruleId}/rollback", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("version", equalTo(3));

        // Verify version count: CREATE(1) + UPDATE(2) + ROLLBACK(3) = 3 entries
        long count = ruleVersionRepository.countByRuleId((long) ruleId);
        assert count == 3 : "Expected 3 version entries, got " + count;
    }
}
