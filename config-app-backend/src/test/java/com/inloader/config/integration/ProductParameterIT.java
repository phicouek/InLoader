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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ProductParameterIT {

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
    private ParameterRepository parameterRepository;

    @Autowired
    private ProductParameterRepository productParameterRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    private Product testProduct;
    private Parameter testParameter;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        productParameterRepository.deleteAll();
        productRepository.deleteAll();
        parameterRepository.deleteAll();
        partnerRepository.deleteAll();

        testProduct = new Product();
        testProduct.setProductCode("PP-PRODUCT");
        testProduct.setName("Test Product");
        testProduct.setActive(true);
        testProduct.setCreatedBy("test");
        testProduct.setUpdatedBy("test");
        testProduct = productRepository.save(testProduct);

        testParameter = new Parameter();
        testParameter.setParameterCode("PP-PARAM");
        testParameter.setDisplayName("Test Parameter");
        testParameter.setDataType("NUMERIC");
        testParameter.setCreatedBy("test");
        testParameter.setUpdatedBy("test");
        testParameter = parameterRepository.save(testParameter);
    }

    @Test
    void shouldLinkParameterToProduct() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "parameterId": %d,
                    "displayOrder": 1
                }
                """.formatted(testParameter.getId()))
        .when()
            .post("/api/v1/products/{productId}/parameters", testProduct.getId())
        .then()
            .statusCode(201);

        given()
        .when()
            .get("/api/v1/products/{productId}/parameters", testProduct.getId())
        .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("[0].parameterCode", equalTo("PP-PARAM"));
    }

    @Test
    void shouldRejectDuplicateLink() {
        linkParameter(testProduct, testParameter, 0);

        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "parameterId": %d,
                    "displayOrder": 1
                }
                """.formatted(testParameter.getId()))
        .when()
            .post("/api/v1/products/{productId}/parameters", testProduct.getId())
        .then()
            .statusCode(409);
    }

    @Test
    void shouldUnlinkParameter() {
        linkParameter(testProduct, testParameter, 0);

        given()
        .when()
            .delete("/api/v1/products/{productId}/parameters/{parameterId}",
                    testProduct.getId(), testParameter.getId())
        .then()
            .statusCode(204);

        given()
        .when()
            .get("/api/v1/products/{productId}/parameters", testProduct.getId())
        .then()
            .statusCode(200)
            .body("$", hasSize(0));
    }

    @Test
    void shouldListLinkedParameters() {
        Parameter param2 = new Parameter();
        param2.setParameterCode("PP-PARAM-2");
        param2.setDisplayName("Second Parameter");
        param2.setDataType("TEXT");
        param2.setCreatedBy("test");
        param2.setUpdatedBy("test");
        param2 = parameterRepository.save(param2);

        linkParameter(testProduct, testParameter, 1);
        linkParameter(testProduct, param2, 2);

        given()
        .when()
            .get("/api/v1/products/{productId}/parameters", testProduct.getId())
        .then()
            .statusCode(200)
            .body("$", hasSize(2));
    }

    private void linkParameter(Product product, Parameter parameter, int displayOrder) {
        ProductParameter pp = new ProductParameter();
        pp.setProduct(product);
        pp.setParameter(parameter);
        pp.setDisplayOrder(displayOrder);
        productParameterRepository.save(pp);
    }
}
