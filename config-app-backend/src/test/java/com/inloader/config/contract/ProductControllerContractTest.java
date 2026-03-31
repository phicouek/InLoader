package com.inloader.config.contract;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.repository.PartnerRepository;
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
class ProductControllerContractTest {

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

    private Partner testPartner;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        productRepository.deleteAll();
        partnerRepository.deleteAll();

        testPartner = new Partner();
        testPartner.setPartnerCode("CONTRACT-PARTNER");
        testPartner.setName("Contract Test Partner");
        testPartner.setActive(true);
        testPartner.setCreatedBy("test");
        testPartner.setUpdatedBy("test");
        testPartner = partnerRepository.save(testPartner);
    }

    @Test
    void shouldCreateProduct() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "productCode": "AUTO-001",
                    "name": "Auto Insurance",
                    "partnerId": %d
                }
                """.formatted(testPartner.getId()))
        .when()
            .post("/api/v1/products")
        .then()
            .statusCode(201)
            .body("productCode", equalTo("AUTO-001"))
            .body("name", equalTo("Auto Insurance"))
            .body("active", equalTo(true))
            .body("id", notNullValue())
            .body("partnerId", equalTo(testPartner.getId().intValue()));
    }

    @Test
    void shouldCreateGlobalProduct() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "productCode": "GLOBAL-001",
                    "name": "Global Product"
                }
                """)
        .when()
            .post("/api/v1/products")
        .then()
            .statusCode(201)
            .body("productCode", equalTo("GLOBAL-001"))
            .body("partnerId", equalTo(null));
    }

    @Test
    void shouldRejectDuplicateProductCodeInSameScope() {
        createProduct("DUP-CODE", "First Product", testPartner.getId());

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "productCode": "DUP-CODE",
                    "name": "Second Product",
                    "partnerId": %d
                }
                """.formatted(testPartner.getId()))
        .when()
            .post("/api/v1/products")
        .then()
            .statusCode(409);
    }

    @Test
    void shouldListProductsWithPartnerFilter() {
        createProduct("P1", "Product 1", testPartner.getId());
        createProduct("P2", "Product 2", null);

        given()
            .queryParam("partnerId", testPartner.getId())
        .when()
            .get("/api/v1/products")
        .then()
            .statusCode(200)
            .body("content", hasSize(1))
            .body("content[0].productCode", equalTo("P1"));
    }

    @Test
    void shouldGetProductDetailWithParameters() {
        Product product = createProduct("DETAIL-TEST", "Detail Product", testPartner.getId());

        given()
        .when()
            .get("/api/v1/products/{id}", product.getId())
        .then()
            .statusCode(200)
            .body("productCode", equalTo("DETAIL-TEST"))
            .body("parameters", notNullValue())
            .body("ruleCount", notNullValue());
    }

    @Test
    void shouldUpdateProduct() {
        Product product = createProduct("UPD-TEST", "Original", testPartner.getId());

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "productCode": "UPD-TEST",
                    "name": "Updated",
                    "active": false,
                    "partnerId": %d
                }
                """.formatted(testPartner.getId()))
        .when()
            .put("/api/v1/products/{id}", product.getId())
        .then()
            .statusCode(200)
            .body("name", equalTo("Updated"))
            .body("active", equalTo(false));
    }

    @Test
    void shouldDeleteProduct() {
        Product product = createProduct("DEL-TEST", "Delete Me", testPartner.getId());

        given()
        .when()
            .delete("/api/v1/products/{id}", product.getId())
        .then()
            .statusCode(204);

        given()
        .when()
            .get("/api/v1/products/{id}", product.getId())
        .then()
            .statusCode(404);
    }

    private Product createProduct(String code, String name, Long partnerId) {
        Product product = new Product();
        product.setProductCode(code);
        product.setName(name);
        product.setActive(true);
        if (partnerId != null) {
            product.setPartner(partnerRepository.findById(partnerId).orElse(null));
        }
        product.setCreatedBy("test");
        product.setUpdatedBy("test");
        return productRepository.save(product);
    }
}
