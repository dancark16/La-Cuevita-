package com.tienda;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Super administrador, administrador y clienta: quién puede qué, y la política de contraseñas. */
class AccountsAndRolesTest extends IntegrationTestBase {

    private static final String STRONG = "Rosa-Azul#2026!";

    private static String newEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@lacuevita.test";
    }

    private static String roleOf(String accessToken) throws Exception {
        String payload = new String(Base64.getUrlDecoder().decode(accessToken.split("\\.")[1]), StandardCharsets.UTF_8);
        return JSON.readTree(payload).get("role").asText();
    }

    private ResultActions createAccount(String email, String password, String role) throws Exception {
        return adminPost("/api/admin/users", Map.of("email", email, "password", password, "role", role));
    }

    private String createAccountOk(String email, String password, String role) throws Exception {
        String body = createAccount(email, password, role).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json(body).get("id").asText();
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json(body).get("accessToken").asText();
    }

    private ResultActions loginAttempt(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of("email", email, "password", password))));
    }

    // ------------------------------------------------------------ quién es quién

    @Test
    @DisplayName("El administrador inicial que crea el sistema es super administrador")
    void bootstrapAccountIsSuperAdmin() throws Exception {
        assertThat(roleOf(adminToken())).isEqualTo("SUPERADMIN");
    }

    @Test
    @DisplayName("El super administrador crea un administrador con contraseña fuerte y este puede ingresar")
    void superAdminCreatesAdmin() throws Exception {
        String email = newEmail("admin");
        createAccountOk(email, STRONG, "ADMIN");

        assertThat(roleOf(login(email, STRONG))).isEqualTo("ADMIN");
    }

    // ------------------------------------------------------------ lo que un administrador no puede

    @Test
    @DisplayName("Solo el super administrador puede borrar pedidos")
    void onlySuperAdminDeletesOrders() throws Exception {
        String email = newEmail("admin");
        createAccountOk(email, STRONG, "ADMIN");
        String path = "/api/admin/orders/" + UUID.randomUUID();

        mvc.perform(delete(path).header("Authorization", "Bearer " + login(email, STRONG)))
                .andExpect(status().isForbidden());
        // al super administrador sí se le deja pasar: aquí solo falta el pedido
        asAdmin(delete(path)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un administrador usa el panel pero no puede tocar las cuentas")
    void adminCannotManageAccounts() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");
        String adminToken = login(email, STRONG);
        String bearer = "Bearer " + adminToken;

        // el panel sí
        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/orders/stats").header("Authorization", bearer)).andExpect(status().isOk());

        // las cuentas no: ni ver, ni crear, ni cambiar, ni mandar enlaces
        mvc.perform(get("/api/admin/users").header("Authorization", bearer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(Map.of("email", newEmail("x"), "password", STRONG, "role", "ADMIN"))))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/admin/users/" + id).header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/" + id + "/reset-link").header("Authorization", bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Un administrador no puede ascenderse a sí mismo a super administrador")
    void adminCannotPromoteSelf() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");

        mvc.perform(patch("/api/admin/users/" + id).header("Authorization", "Bearer " + login(email, STRONG))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Una clienta no entra al panel ni a las cuentas")
    void customerCannotReachPanelOrAccounts() throws Exception {
        String bearer = "Bearer " + newCustomerToken();
        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").header("Authorization", bearer)).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ contraseñas al crear cuentas

    @Test
    @DisplayName("No se puede crear una cuenta del panel con contraseña débil")
    void weakPanelPasswordsAreRejected() throws Exception {
        for (String weak : new String[]{"Aa1!aaaa", "abcdefghijkl", "Password123!xyz", "1234567890123"}) {
            createAccount(newEmail("admin"), weak, "ADMIN").andExpect(status().isBadRequest());
        }
        createAccount(newEmail("super"), "abcdefghijkl", "SUPERADMIN").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("El mensaje de error dice qué le falta a la contraseña")
    void errorMessageSaysWhatIsMissing() throws Exception {
        createAccount(newEmail("admin"), "Corta1!x", "ADMIN")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("12 caracteres")));
    }

    @Test
    @DisplayName("Una cuenta de cliente sí puede tener una contraseña normal")
    void customerAccountAcceptsOrdinaryPassword() throws Exception {
        createAccountOk(newEmail("clienta"), "mi casita azul", "CUSTOMER");
    }

    // ------------------------------------------------------------ cambiar el tipo de cuenta

    @Test
    @DisplayName("Al ascender a alguien a administrador, con su próximo ingreso ya entra al panel")
    void promotingCustomerToAdminGivesPanelAccess() throws Exception {
        String email = newEmail("clienta");
        String id = createAccountOk(email, "mi casita azul", "CUSTOMER");
        mvc.perform(get("/api/admin/orders").header("Authorization", "Bearer " + login(email, "mi casita azul")))
                .andExpect(status().isForbidden());

        adminPatch(id, "{\"role\":\"ADMIN\"}").andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));

        mvc.perform(get("/api/admin/orders").header("Authorization", "Bearer " + login(email, "mi casita azul")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Quien está desactivado ya no puede ingresar")
    void disabledAccountCannotLogin() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");

        adminPatch(id, "{\"enabled\":false}").andExpect(status().isOk());

        loginAttempt(email, STRONG).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El super administrador no puede desactivarse ni quitarse el rol a sí mismo")
    void superAdminCannotLockHimselfOut() throws Exception {
        String body = asAdmin(get("/api/admin/users").param("q", ADMIN_EMAIL)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String myId = json(body).get("content").get(0).get("id").asText();

        adminPatch(myId, "{\"enabled\":false}").andExpect(status().isBadRequest());
        adminPatch(myId, "{\"role\":\"ADMIN\"}").andExpect(status().isBadRequest());
    }

    private ResultActions adminPatch(String id, String json) throws Exception {
        return asAdmin(patch("/api/admin/users/" + id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ------------------------------------------------------------ eliminar cuentas

    private ResultActions adminDelete(String id) throws Exception {
        return asAdmin(delete("/api/admin/users/" + id));
    }

    @Test
    @DisplayName("El super administrador elimina una cuenta sin pedidos y desaparece de verdad")
    void superAdminDeletesAccountWithoutOrders() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");

        adminDelete(id).andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(true));

        loginAttempt(email, STRONG).andExpect(status().isUnauthorized());
        String list = asAdmin(get("/api/admin/users").param("q", email)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(json(list).get("content")).isEmpty();
    }

    @Test
    @DisplayName("Una cuenta con pedidos no se borra: queda desactivada y el pedido se conserva")
    void accountWithOrdersIsDeactivatedNotDeleted() throws Exception {
        String email = newEmail("clienta");
        String registered = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(Map.of("email", email, "password", CUSTOMER_PASSWORD))))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        String token = json(registered).get("accessToken").asText();
        UUID orderId = placeOrder(token, newVariant(5, "20.00"), 1);
        String id = json(asAdmin(get("/api/admin/users").param("q", email)).andReturn().getResponse().getContentAsString())
                .get("content").get(0).get("id").asText();

        adminDelete(id).andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(false));

        loginAttempt(email, CUSTOMER_PASSWORD).andExpect(status().isUnauthorized());
        assertThat(orderAsAdmin(orderId).get("status").asText()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Se puede eliminar a un administrador que ya hizo cambios de stock: el historial se conserva")
    void deletingAdminWhoMadeStockMovementsKeepsHistory() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");
        String bearer = "Bearer " + login(email, STRONG);
        var variant = newVariant(5, "20.00");
        UUID orderId = placeOrder(newCustomerToken(), variant, 1);
        // el administrador confirma el pago: queda un movimiento de stock a su nombre
        mvc.perform(post("/api/admin/orders/" + orderId + "/confirm-payment").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        adminDelete(id).andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(true));

        assertThat(orderAsAdmin(orderId).get("status").asText()).isEqualTo("PAID");
        assertThat(stockOf(variant).getQuantityOnHand()).isEqualTo(4);
    }

    @Test
    @DisplayName("Un administrador normal no puede eliminar cuentas")
    void adminCannotDeleteAccounts() throws Exception {
        String email = newEmail("admin");
        createAccountOk(email, STRONG, "ADMIN");
        String victim = createAccountOk(newEmail("clienta"), "mi casita azul", "CUSTOMER");

        mvc.perform(delete("/api/admin/users/" + victim).header("Authorization", "Bearer " + login(email, STRONG)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("El super administrador no puede eliminar su propia cuenta")
    void superAdminCannotDeleteHimself() throws Exception {
        String body = asAdmin(get("/api/admin/users").param("q", ADMIN_EMAIL)).andReturn().getResponse().getContentAsString();
        adminDelete(json(body).get("content").get(0).get("id").asText()).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Al eliminar una cuenta, su sesión abierta deja de servir (401, no un error del servidor)")
    void deletedAccountSessionStopsWorking() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");
        String bearer = "Bearer " + login(email, STRONG);
        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isOk());

        adminDelete(id).andExpect(status().isOk());

        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Al desactivar una cuenta, su sesión abierta deja de servir al instante")
    void disabledAccountSessionStopsWorking() throws Exception {
        String email = newEmail("admin");
        String id = createAccountOk(email, STRONG, "ADMIN");
        String bearer = "Bearer " + login(email, STRONG);
        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isOk());

        adminPatch(id, "{\"enabled\":false}").andExpect(status().isOk());

        mvc.perform(get("/api/admin/orders").header("Authorization", bearer)).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------ registro de clientas

    @Test
    @DisplayName("Una clienta no puede registrarse con una contraseña obvia")
    void registrationRejectsObviousPasswords() throws Exception {
        for (String weak : new String[]{"12345678", "password", "aaaaaaaaaa", "corta1"}) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(JSON.writeValueAsString(Map.of("email", newEmail("c"), "password", weak))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------------ cambiar la propia contraseña

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mvc.perform(put("/api/account/password").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of("currentPassword", current, "newPassword", next))));
    }

    @Test
    @DisplayName("Cambiar la contraseña: pide la actual, aplica la política y deja la nueva funcionando")
    void changeOwnPassword() throws Exception {
        String email = newEmail("admin");
        createAccountOk(email, STRONG, "ADMIN");
        String token = login(email, STRONG);

        changePassword(token, "no-es-la-actual", "Nueva-Clave#9087").andExpect(status().isBadRequest());
        changePassword(token, STRONG, STRONG).andExpect(status().isBadRequest());
        changePassword(token, STRONG, "debil").andExpect(status().isBadRequest());
        changePassword(token, STRONG, "Password123!xyz").andExpect(status().isBadRequest());

        String body = changePassword(token, STRONG, "Nueva-Clave#9087").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode response = json(body);
        assertThat(roleOf(response.get("accessToken").asText())).isEqualTo("ADMIN");

        loginAttempt(email, STRONG).andExpect(status().isUnauthorized());
        assertThat(login(email, "Nueva-Clave#9087")).isNotBlank();
    }

    @Test
    @DisplayName("Quien adivina la contraseña actual muchas veces queda bloqueado")
    void changePasswordIsThrottled() throws Exception {
        String email = newEmail("admin");
        createAccountOk(email, STRONG, "ADMIN");
        String token = login(email, STRONG);

        for (int i = 0; i < 5; i++) {
            changePassword(token, "equivocada-" + i, "Nueva-Clave#9087").andExpect(status().isBadRequest());
        }
        changePassword(token, STRONG, "Nueva-Clave#9087").andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("Sin iniciar sesión no se puede cambiar una contraseña")
    void changePasswordNeedsLogin() throws Exception {
        mvc.perform(put("/api/account/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"x\",\"newPassword\":\"Nueva-Clave#9087\"}"))
                .andExpect(status().is4xxClientError());
    }
}
