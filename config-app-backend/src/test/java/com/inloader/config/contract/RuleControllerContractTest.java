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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class RuleControllerContractTest {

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
    private Partner testPartner;
    private Parameter testParameter;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        productParameterRepository.deleteAll();
        productRepository.deleteAll();
        parameterRepository.deleteAll();
        partnerRepository.deleteAll();

        testPartner = new Partner();
        testPartner.setPartnerCode("RULE-PARTNER");
        testPartner.setName("Rule Test Partner");
        testPartner.setActive(true);
        testPartner.setCreatedBy("test");
        testPartner.setUpdatedBy("test");
        testPartner = partnerRepository.save(testPartner);

        testProduct = new Product();
        testProduct.setProductCode("RULE-PRODUCT");
        testProduct.setName("Rule Test Product");
        testProduct.setActive(true);
        testProduct.setPartner(testPartner);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);

        testParameter = new Parameter();
        testParameter.setParameterCode("DRIVER_AGE");
        testParameter.setDisplayName("Driver Age");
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
    void shouldCreateRuleWithConditions() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Young Driver Rule",
                    "priority": 1,
                    "active": true,
                    "partnerId": %d,
                    "conditions": [
                        {
                            "parameterId": %d,
                            "conditionType": "RANGE",
                            "rangeMin": "18",
                            "rangeMax": "25",
                            "rangeMinInclusive": true,
                            "rangeMaxInclusive": true
                        }
                    ]
                }
                """.formatted(testPartner.getId(), testParameter.getId()))
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .body("name", equalTo("Young Driver Rule"))
            .body("priority", equalTo(1))
            .body("conditions", hasSize(1))
            .body("conditions[0].conditionType", equalTo("RANGE"))
            .body("id", notNullValue());
    }

    @Test
    void shouldListRulesForProduct() {
        createRule("Rule A", 1);
        createRule("Rule B", 2);

        given()
        .when()
            .get("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(200)
            .body("content", hasSize(2));
    }

    @Test
    void shouldGetRuleDetail() {
        int ruleId = createRule("Detail Rule", 1);

        given()
        .when()
            .get("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("name", equalTo("Detail Rule"))
            .body("priority", equalTo(1));
    }

    @Test
    void shouldUpdateRule() {
        int ruleId = createRule("Original", 1);

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "Updated Rule",
                    "priority": 2,
                    "active": false
                }
                """)
        .when()
            .put("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(200)
            .body("name", equalTo("Updated Rule"))
            .body("priority", equalTo(2))
            .body("active", equalTo(false));
    }

    @Test
    void shouldDeleteRule() {
        int ruleId = createRule("Delete Me", 1);

        given()
        .when()
            .delete("/api/v1/products/{productId}/rules/{ruleId}", testProduct.getId(), ruleId)
        .then()
            .statusCode(204);
    }

    @Test
    void shouldFilterRulesByPartner() {
        createRule("Partner Rule", 1);

        given()
            .queryParam("partnerId", testPartner.getId())
        .when()
            .get("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(200)
            .body("content", hasSize(1));
    }

    private int createRule(String name, int priority) {
        return given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "name": "%s",
                    "priority": %d,
                    "active": true,
                    "partnerId": %d
                }
                """.formatted(name, priority, testPartner.getId()))
        .when()
            .post("/api/v1/products/{productId}/rules", testProduct.getId())
        .then()
            .statusCode(201)
            .extract().path("id");
    }
}
