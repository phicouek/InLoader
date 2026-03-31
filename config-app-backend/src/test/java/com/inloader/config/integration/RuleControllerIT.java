package com.inloader.config.integration;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.model.ProductParameter;
import com.inloader.config.domain.repository.ParameterRepository;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductParameterRepository;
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
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class RuleControllerIT {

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

    @Autowired
    private RuleVersionRepository ruleVersionRepository;

    private Product testProduct;
    private Partner testPartner;
    private Parameter testParameter;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        ruleVersionRepository.deleteAll();
        productParameterRepository.deleteAll();
        productRepository.deleteAll();
        parameterRepository.deleteAll();
        partnerRepository.deleteAll();

        testPartner = new Partner();
        testPartner.setPartnerCode("IT-PARTNER");
        testPartner.setName("IT Partner");
        testPartner.setActive(true);
        testPartner.setCreatedBy("test");
        testPartner.setUpdatedBy("test");
        testPartner = partnerRepository.save(testPartner);

        testProduct = new Product();
        testProduct.setProductCode("IT-PRODUCT");
        testProduct.setName("IT Product");
        testProduct.setActive(true);
        testProduct.setPartner(testPartner);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);

        testParameter = new Parameter();
        testParameter.setParameterCode("IT_PARAM");
        testParameter.setDisplayName("IT Parameter");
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
    void shouldCreateRuleWithConditionsAndCreateVersionSnapshot() {
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Age Rule",
                    "priority": 1,
                    "active": true,
                    "partnerId": %d,
                    "conditions": [
                        {
                            "parameterId": %d,
                            "conditionType": "RANGE",
                            "rangeMin": "18",
                            "rangeMax": "25"
                        }
                    ]
                }
                """.formatted(testPartner.getId(), testParameter.getId()))
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("version", equalTo(1))
            .extract().path("id");

        // Verify version snapshot was created
        given()
        .when()
            .get("/api/v1/products/{productId}/rules/{ruleId}/versions",
                    testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("content[0].changeType", equalTo("CREATE"))
            .body("content[0].versionNumber", equalTo(1));
    }

    @Test
    void shouldIncrementVersionOnUpdate() {
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Version Rule",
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

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Version Rule Updated",
                    "priority": 2,
                    "active": true
                }
                """)
        .when()
            .put("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("version", equalTo(2))
            .body("name", equalTo("Version Rule Updated"));
    }

    @Test
    void shouldDeleteRuleTogetherWithVersionHistory() {
        int ruleId = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Delete Version Rule",
                    "priority": 1,
                    "active": true
                }
                """)
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .extract().path("id");

        given()
        .when()
            .delete("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(204);

        // Rule versions are removed to satisfy FK constraints on hard delete.
        assert ruleVersionRepository.countByRuleId((long) ruleId) == 0;
    }
}
