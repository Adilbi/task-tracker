package tasktracker.account;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tasktracker.ApiTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Настоящие cookie и CSRF, без подмены пользователя. */
class AccountApiTest extends ApiTest {
    private static final String PASSWORD = "correct-horse";

    private MockHttpServletResponse send(MockHttpServletRequestBuilder builder, String body, Cookie session) throws Exception {
        Cookie csrf = mvc.perform(get("/api/auth/me")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(csrf, "первый же GET должен выдать CSRF-cookie");
        builder.cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue()).contentType(MediaType.APPLICATION_JSON).content(body);
        if (session != null) {
            builder.cookie(session);
        }
        return mvc.perform(builder).andReturn().getResponse();
    }

    private MockHttpServletResponse register(String email, String password) throws Exception {
        return send(post("/api/auth/register"),
                "{\"name\":\"Аня\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}", null);
    }

    private MockHttpServletResponse login(String email, String password) throws Exception {
        return send(post("/api/auth/login"), "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}", null);
    }

    private int me(Cookie session) throws Exception {
        return mvc.perform(get("/api/auth/me").cookie(session)).andReturn().getResponse().getStatus();
    }

    @Test
    void registerLoginLogout() throws Exception {
        String email = newEmail();
        MockHttpServletResponse registered = register(email, PASSWORD);
        assertEquals(201, registered.getStatus());
        assertEquals(200, me(registered.getCookie("SESSION")));
        assertEquals(409, register(email.toUpperCase(), PASSWORD).getStatus());

        Cookie session = login(email.toUpperCase(), PASSWORD).getCookie("SESSION");
        assertEquals(200, me(session));
        assertEquals(204, send(post("/api/auth/logout"), "", session).getStatus());
        assertEquals(401, me(session));
    }

    @Test
    void anonymousAndMissingCsrfAreRejected() throws Exception {
        assertEquals(401, mvc.perform(get("/api/tasks")).andReturn().getResponse().getStatus());
        int withoutCsrf = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse().getStatus();
        assertTrue(withoutCsrf == 401 || withoutCsrf == 403);
    }

    @Test
    void weakAndTooLongPasswordsAreRejected() throws Exception {
        assertEquals(400, register(newEmail(), "short").getStatus());
        assertEquals(400, register(newEmail(), "ж".repeat(40)).getStatus());
    }

    @Test
    void bruteForceIsBlocked() throws Exception {
        String email = newEmail();
        register(email, PASSWORD);
        for (int i = 0; i < 10; i++) {
            assertEquals(401, login(email, "wrong-password").getStatus());
        }
        assertEquals(429, login(email, PASSWORD).getStatus());
    }

    @Test
    void passwordChangeClosesOtherSessions() throws Exception {
        String email = newEmail();
        Cookie first = register(email, PASSWORD).getCookie("SESSION");
        Cookie second = login(email, PASSWORD).getCookie("SESSION");
        String body = "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"another-horse\"}";

        assertEquals(204, send(post("/api/auth/password"), body, second).getStatus());
        assertEquals(401, me(first));
        assertEquals(200, me(second));
        assertEquals(401, login(email, PASSWORD).getStatus());
    }

    @Test
    void accountDeletionNeedsPassword() throws Exception {
        String email = newEmail();
        Cookie session = register(email, PASSWORD).getCookie("SESSION");
        assertEquals(400, send(delete("/api/auth/me"), "{\"password\":\"wrong-password\"}", session).getStatus());
        assertEquals(204, send(delete("/api/auth/me"), "{\"password\":\"" + PASSWORD + "\"}", session).getStatus());
        assertEquals(401, me(session));
        assertEquals(401, login(email, PASSWORD).getStatus());
    }
}
