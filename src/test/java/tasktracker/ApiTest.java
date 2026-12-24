package tasktracker;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tasktracker.account.AccountPrincipal;
import tasktracker.account.AppUser;
import tasktracker.account.AppUserRepository;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Каждый тест работает под своим новым пользователем, поэтому чистить базу не нужно. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTest {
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
