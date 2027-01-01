package com.tarkev.ordermanagement.product.api;

import com.tarkev.ordermanagement.product.application.*;
import com.tarkev.ordermanagement.product.application.GetProductUseCase;
import com.tarkev.ordermanagement.product.domain.Product;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.security.web.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductHandler.class)
@Import(SecurityConfiguration.class)
class ProductAdminAuthorizationTest {

    private static final String BODY = """
            {"name": "Mechanical Keyboard", "priceCents": 8990}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean CreateProductUseCase createProduct;
    @MockitoBean UpdateProductUseCase updateProduct;
    @MockitoBean DeactivateProductUseCase deactivateProduct;
    @MockitoBean BrowseProductsUseCase browseProducts;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean GetProductUseCase getProduct;

    @Test
    void customerCannotCreateProduct() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .with(jwt().jwt(token -> token.subject("customer-123")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoInteractions(createProduct);
    }

    @Test
    void adminCanCreateProduct() throws Exception {
        given(createProduct.execute(any())).willReturn(Product.create(
                ProductId.newId(), "Mechanical Keyboard", 8990L));
        mvc.perform(post("/api/v1/products")
                        .with(jwt().authorities(
                                new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }
}
