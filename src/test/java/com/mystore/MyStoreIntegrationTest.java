package com.mystore;

import com.mystore.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:mystore;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "ADMIN_EMAIL=admin@example.test",
    "ADMIN_PASSWORD=SamplePass123"
})
@AutoConfigureMockMvc
class MyStoreIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired com.mystore.repository.ProductRepository productRepository;
    @Autowired PasswordEncoder passwords;
    @Autowired ObjectMapper mapper;

    private void register(String email) throws Exception {
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Test Shopper\",\"email\":\"" + email + "\",\"password\":\"SamplePass123\"}"))
            .andExpect(status().isCreated());
    }

    private MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/login").with(csrf())
            .param("email", email).param("password", "SamplePass123"))
            .andExpect(status().isNoContent()).andReturn().getRequest().getSession(false);
    }

    @Test
    void productsAndFrontendAreServed() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(68))
            .andExpect(jsonPath("$[0].price").value(119900));
        mvc.perform(get("/api/products")).andExpect(jsonPath("$[0].stock").value(10));
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/script.js")).andExpect(status().isOk());
        mvc.perform(get("/cart.html")).andExpect(status().isOk());
    }

    @Test
    void registrationHashesPasswordAndRejectsDuplicate() throws Exception {
        register("register@example.test");
        var account = accounts.findByEmail("register@example.test").orElseThrow();
        assertNotEquals("SamplePass123", account.passwordHash);
        assertTrue(passwords.matches("SamplePass123", account.passwordHash));
        mvc.perform(post("/api/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Another\",\"email\":\"register@example.test\",\"password\":\"SamplePass123\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void csrfAndAuthenticationAreRequired() throws Exception {
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/login").with(csrf())
            .param("email", "unknown@example.test").param("password", "bad"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void browserCsrfLoginAndLogoutWork() throws Exception {
        register("browser@example.test");
        var tokenResult = mvc.perform(get("/api/csrf")).andExpect(status().isOk()).andReturn();
        JsonNode token = mapper.readTree(tokenResult.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) tokenResult.getRequest().getSession(false);
        var loginResult = mvc.perform(post("/api/login").session(session)
            .header(token.get("headerName").asText(), token.get("token").asText())
            .param("email", "browser@example.test").param("password", "SamplePass123"))
            .andExpect(status().isNoContent()).andReturn();
        session = (MockHttpSession) loginResult.getRequest().getSession(false);
        mvc.perform(get("/api/me").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true));
        var newToken = mvc.perform(get("/api/csrf").session(session)).andReturn();
        token = mapper.readTree(newToken.getResponse().getContentAsString());
        mvc.perform(post("/api/logout").session(session)
            .header(token.get("headerName").asText(), token.get("token").asText()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
    }

    @Test
    void cartQuantityAndWishlistPersistForOneUser() throws Exception {
        register("cart@example.test");
        MockHttpSession session = login("cart@example.test");
        mvc.perform(post("/api/cart/1").session(session).with(csrf())).andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(119900));
        mvc.perform(put("/api/cart/1").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"quantity\":2}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(239800));
        mvc.perform(post("/api/wishlist/1").session(session).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0]").value(1));
        session = login("cart@example.test");
        mvc.perform(get("/api/cart").session(session)).andExpect(jsonPath("$.items[0].quantity").value(2));
        mvc.perform(get("/api/wishlist").session(session)).andExpect(jsonPath("$[0]").value(1));
        mvc.perform(put("/api/cart/1").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"quantity\":100}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/cart/1").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"quantity\":0}")).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void ordersUseDatabasePricesAndOtherAccountsCannotReadThem() throws Exception {
        register("order@example.test");
        MockHttpSession shopper = login("order@example.test");
        mvc.perform(post("/api/cart/6").session(shopper).with(csrf())).andExpect(status().isOk());
        String checkout = "{\"name\":\"Demo\",\"email\":\"order@example.test\",\"phone\":\"9876543210\",\"address\":\"Sample address\",\"pin\":\"411001\",\"payment\":\"Demo COD\",\"total\":1}";
        mvc.perform(post("/api/orders").session(shopper).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(checkout))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(24999))
            .andExpect(jsonPath("$.items[0].quantity").value(1));
        mvc.perform(get("/api/cart").session(shopper)).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get("/api/orders").session(shopper)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/orders").session(shopper).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(checkout))
            .andExpect(status().isBadRequest());
        register("other@example.test");
        MockHttpSession other = login("other@example.test");
        mvc.perform(get("/api/orders").session(other)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/cart").session(other)).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get("/api/wishlist").session(other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void adminOnlyInventoryAndStockControl() throws Exception {
        register("stock@example.test");
        MockHttpSession shopper = login("stock@example.test");
        mvc.perform(get("/api/admin/products").session(shopper)).andExpect(status().isForbidden());
        mvc.perform(get("/admin.html").session(shopper)).andExpect(status().isForbidden());
        MockHttpSession admin = login("admin@example.test");
        mvc.perform(get("/api/me").session(admin)).andExpect(jsonPath("$.admin").value(true));
        mvc.perform(get("/admin.html").session(admin)).andExpect(status().isOk());
        String product = "{\"name\":\"Test Product\",\"price\":1200,\"category\":\"Electronics\",\"image\":\"\",\"stock\":2,\"active\":true}";
        var created = mvc.perform(post("/api/admin/products").session(admin).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(product))
            .andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        String cartPath = "/api/cart/" + id;
        mvc.perform(post(cartPath).session(shopper).with(csrf())).andExpect(status().isOk());
        mvc.perform(put(cartPath).session(shopper).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"quantity\":3}")).andExpect(status().isUnprocessableEntity());
        mvc.perform(put(cartPath).session(shopper).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"quantity\":2}")).andExpect(status().isOk());
        String checkout = "{\"name\":\"Demo\",\"email\":\"stock@example.test\",\"phone\":\"9876543210\",\"address\":\"Sample address\",\"pin\":\"411001\",\"payment\":\"Demo UPI\"}";
        mvc.perform(post("/api/orders").session(shopper).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(checkout)).andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(2400));
        mvc.perform(post(cartPath).session(shopper).with(csrf())).andExpect(status().isUnprocessableEntity());
        assertEquals(0, productRepository.findById(id).orElseThrow().stock);
        mvc.perform(put("/api/admin/products/" + id).session(admin).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(product.replace("1200", "1400")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.price").value(1400));
        mvc.perform(delete("/api/admin/products/" + id).session(admin).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/products")).andExpect(jsonPath("$[?(@.id == "+id+")]").isEmpty());
        mvc.perform(get("/api/orders").session(shopper)).andExpect(jsonPath("$[0].total").value(2400));
    }
}
