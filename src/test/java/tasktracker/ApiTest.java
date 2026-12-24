package tasktracker;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tasktracker.account.AccountPrincipal;
import tasktracker.account.AppUser;
import tasktracker.account.AppUserRepository;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Каждый тест работает под своим новым пользователем, поэтому чистить базу не нужно. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTest {
    /** Письма, пришедшие в подставной почтовый сервис. */
    protected static final BlockingQueue<String> SENT_MAIL = new LinkedBlockingQueue<>();

    @DynamicPropertySource
    static void fakeMailService(DynamicPropertyRegistry registry) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v3/smtp/email", exchange -> {
            boolean authorized = "test-key".equals(exchange.getRequestHeaders().getFirst("api-key"));
            SENT_MAIL.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(authorized ? 201 : 401, -1);
            exchange.close();
        });
        server.start();
        registry.add("tasktracker.mail.url", () -> "http://localhost:" + server.getAddress().getPort());
        registry.add("tasktracker.mail.api-key", () -> "test-key");
        registry.add("tasktracker.mail.from", () -> "tracker@example.com");
        registry.add("tasktracker.public-url", () -> "https://tracker.example/");
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    private AppUserRepository users;

    protected AccountPrincipal newUser() {
        AppUser saved = users.save(new AppUser(newEmail(), "Тест", "x"));
        return new AccountPrincipal(saved.getId(), "x");
    }

    protected static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    protected ResultActions call(AccountPrincipal as, HttpMethod method, String url, String body) throws Exception {
        var builder = request(method, url).with(user(as)).with(csrf());
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(builder);
    }

    protected long create(AccountPrincipal as, String url, String body) throws Exception {
        String json = call(as, HttpMethod.POST, url, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
