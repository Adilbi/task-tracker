package tasktracker.history;

import org.junit.jupiter.api.Test;
import tasktracker.ApiTest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HistoryApiTest extends ApiTest {

    @Test
    void repeatedViewMovesItemUpAndTitleStaysFresh() throws Exception {
        var me = newUser();
        long task = create(me, "/api/tasks", "{\"title\":\"старое\"}");
        long epic = create(me, "/api/epics", "{\"title\":\"эпик\"}");
        String viewTask = "{\"kind\":\"TASK\",\"id\":" + task + "}";
        call(me, POST, "/api/history", viewTask).andExpect(status().isNoContent());
        call(me, POST, "/api/history", "{\"kind\":\"EPIC\",\"id\":" + epic + "}").andExpect(status().isNoContent());
        call(me, GET, "/api/history", null).andExpect(jsonPath("$[*].title", contains("эпик", "старое")));

        call(me, POST, "/api/history", viewTask);
        call(me, PUT, "/api/tasks/" + task, "{\"title\":\"новое\"}");
        call(me, GET, "/api/history", null).andExpect(jsonPath("$[*].title", contains("новое", "эпик")));

        call(me, DELETE, "/api/history", null).andExpect(status().isNoContent());
        call(me, GET, "/api/history", null).andExpect(jsonPath("$", hasSize(0)));
    }
}
