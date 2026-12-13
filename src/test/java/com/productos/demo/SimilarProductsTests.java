package com.productos.demo;

import java.net.http.HttpTimeoutException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.productos.demo.api.ProductApiClient;
import com.productos.demo.controllers.SimilarProductsController;
import com.productos.demo.services.SimilarProductsServiceImpl;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimilarProductsTests {

    private static final String BASE_URL = "http://products.test";
    private static final String DRESS =
            """
            {"id":"2","name":"Dress","price":19.99,"availability":true}
            """;
    private static final String BLAZER =
            """
            {"id":"3","name":"Blazer","price":29.99,"availability":false}
            """;

    private ExecutorService executor;
    private ValidatorFactory validatorFactory;
    private MockRestServiceServer upstream;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var client = RestClient.builder().baseUrl(BASE_URL);
        upstream = MockRestServiceServer.bindTo(client).ignoreExpectOrder(true).build();
        executor = Executors.newVirtualThreadPerTaskExecutor();
        validatorFactory = Validation.buildDefaultValidatorFactory();
        var products = new ProductApiClient(client.build(), validatorFactory.getValidator());
        var service = new SimilarProductsServiceImpl(products, executor);
        mvc = MockMvcBuilders.standaloneSetup(new SimilarProductsController(service)).build();
    }

    @AfterEach
    void tearDown() {
        executor.close();
        validatorFactory.close();
        upstream.verify();
    }

    @Test
    void preservesSimilarityOrderAndAcceptsNumericAndStringIds() throws Exception {
        similarIds("[3,\"2\",\"3\"]");
        upstream.expect(requestTo(BASE_URL + "/product/2"))
                .andRespond(withSuccess(DRESS, MediaType.APPLICATION_JSON));
        upstream.expect(requestTo(BASE_URL + "/product/3"))
                .andRespond(withSuccess(BLAZER, MediaType.APPLICATION_JSON));

        mvc.perform(get("/product/1/similar"))
                .andExpect(status().isOk())
                .andExpect(content().json("[" + BLAZER + "," + DRESS + "]", JsonCompareMode.STRICT));
    }

    @Test
    void returnsNotFoundWhenSourceProductIsMissing() throws Exception {
        upstream.expect(requestTo(BASE_URL + "/product/1/similarids"))
                .andRespond(withResourceNotFound());

        mvc.perform(get("/product/1/similar")).andExpect(status().isNotFound());
    }

    @Test
    void returnsEmptyListWhenNoSimilarProductsExist() throws Exception {
        similarIds("[]");

        mvc.perform(get("/product/1/similar"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void returnsAvailableDetailsWhenSomeRequestsFail() throws Exception {
        similarIds("[6,5,2,10000,3]");
        upstream.expect(requestTo(BASE_URL + "/product/6")).andRespond(withServerError());
        upstream.expect(requestTo(BASE_URL + "/product/5")).andRespond(withResourceNotFound());
        upstream.expect(requestTo(BASE_URL + "/product/2"))
                .andRespond(withSuccess(DRESS, MediaType.APPLICATION_JSON));
        upstream.expect(requestTo(BASE_URL + "/product/10000"))
                .andRespond(withException(new HttpTimeoutException("Upstream did not respond")));
        upstream.expect(requestTo(BASE_URL + "/product/3"))
                .andRespond(withSuccess("""
                        {"id":"3","name":"","price":29.99,"availability":false}
                        """, MediaType.APPLICATION_JSON));

        mvc.perform(get("/product/1/similar"))
                .andExpect(status().isOk())
                .andExpect(content().json("[" + DRESS + "]"));
    }

    @Test
    void returnsGatewayTimeoutWhenNoDetailCouldBeLoadedDueToTimeout() throws Exception {
        similarIds("[10000]");
        upstream.expect(requestTo(BASE_URL + "/product/10000"))
                .andRespond(withException(new HttpTimeoutException("Upstream did not respond")));

        mvc.perform(get("/product/1/similar")).andExpect(status().isGatewayTimeout());
    }

    @Test
    void returnsBadGatewayWhenSimilarIdsRequestFails() throws Exception {
        upstream.expect(requestTo(BASE_URL + "/product/1/similarids"))
                .andRespond(withServerError());

        mvc.perform(get("/product/1/similar")).andExpect(status().isBadGateway());
    }

    @Test
    void returnsBadGatewayWhenSimilarIdsContainAnEmptyId() throws Exception {
        similarIds("[2,\"\"]");

        mvc.perform(get("/product/1/similar")).andExpect(status().isBadGateway());
    }

    @Test
    void returnsBadGatewayWhenUpstreamReturnsNoBody() throws Exception {
        similarIds("[2]");
        upstream.expect(requestTo(BASE_URL + "/product/2"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        mvc.perform(get("/product/1/similar")).andExpect(status().isBadGateway());
    }

    @Test
    void returnsBadGatewayWhenTheOnlyDetailViolatesConstraints() throws Exception {
        similarIds("[2]");
        upstream.expect(requestTo(BASE_URL + "/product/2"))
                .andRespond(withSuccess("""
                        {"id":"2","name":"Dress","price":19.99}
                        """, MediaType.APPLICATION_JSON));

        mvc.perform(get("/product/1/similar")).andExpect(status().isBadGateway());
    }

    private void similarIds(String json) {
        upstream.expect(requestTo(BASE_URL + "/product/1/similarids"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }
}
