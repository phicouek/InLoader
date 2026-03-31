package com.inloader.config.performance;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.repository.ParameterRepository;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductRepository;
import com.inloader.config.domain.repository.RuleRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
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

import java.util.ArrayList;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
@Tag("performance")
class ScaleVerificationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("inloader_config_perf")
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
    private RuleRepository ruleRepository;

    private final List<Long> productIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void shouldHandleScaleWithinPerformanceBudget() {
        // Seed partner
        Partner partner = new Partner();
        partner.setPartnerCode("PERF-PARTNER");
        partner.setName("Performance Partner");
        partner.setActive(true);
        partner.setCreatedBy("perf-test");
        partner.setUpdatedBy("perf-test");
        partner = partnerRepository.save(partner);

        // Seed 200 parameters
        for (int i = 0; i < 200; i++) {
            Parameter param = new Parameter();
            param.setParameterCode("PERF_PARAM_" + i);
            param.setDisplayName("Perf Param " + i);
            param.setDataType(i % 2 == 0 ? "NUMERIC" : "TEXT");
            param.setCreatedBy("perf-test");
            param.setUpdatedBy("perf-test");
            parameterRepository.save(param);
        }

        // Seed 100 products
        for (int i = 0; i < 100; i++) {
            Product product = new Product();
            product.setProductCode("PERF-PROD-" + i);
            product.setName("Performance Product " + i);
            product.setActive(true);
            product.setPartner(partner);
            product.setCreatedBy("perf-test");
            product.setUpdatedBy("perf-test");
            product = productRepository.save(product);
            productIds.add(product.getId());
        }

        // Seed 5000 rules across products (50 per product)
        for (int p = 0; p < productIds.size(); p++) {
            Long productId = productIds.get(p);
            for (int r = 0; r < 50; r++) {
                given()
                    .contentType(ContentType.JSON)
                    .body("""
                        {
                            "name": "Perf Rule %d-%d",
                            "priority": %d,
                            "active": true,
                            "outcome": { "outcomeType": "FLAT", "value": 10.0 }
                        }
                        """.formatted(p, r, r + 1))
                .when()
                    .post("/api/v1/products/{productId}/rules", productId)
                .then()
                    .statusCode(201);
            }
        }

        // Verify CRUD p95 < 500ms (measure rule list for a product with 50 rules)
        Long testProductId = productIds.get(0);
        List<Long> crudTimes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long start = System.nanoTime();
            given()
            .when()
                .get("/api/v1/products/{productId}/rules?page=0&size=20", testProductId)
            .then()
                .statusCode(200);
            crudTimes.add((System.nanoTime() - start) / 1_000_000);
        }
        crudTimes.sort(Long::compareTo);
        long crudP95 = crudTimes.get((int) (crudTimes.size() * 0.95));
        assertTrue(crudP95 < 500,
                "CRUD p95 should be < 500ms, was " + crudP95 + "ms");

        // Verify overview p95 < 2s (product with 50 rules)
        List<Long> overviewTimes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long start = System.nanoTime();
            given()
            .when()
                .get("/api/v1/products/{productId}/rules/overview", testProductId)
            .then()
                .statusCode(200);
            overviewTimes.add((System.nanoTime() - start) / 1_000_000);
        }
        overviewTimes.sort(Long::compareTo);
        long overviewP95 = overviewTimes.get((int) (overviewTimes.size() * 0.95));
        assertTrue(overviewP95 < 2000,
                "Overview p95 should be < 2000ms, was " + overviewP95 + "ms");
    }
}
