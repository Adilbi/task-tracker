package tasktracker.epic;

import org.junit.jupiter.api.Test;
import tasktracker.ApiTest;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EpicApiTest extends ApiTest {

    @Test
    void statusIsRecalculatedFromTasks() throws Exception {
        var me = newUser();
        long epic = create(me, "/api/epics", "{\"title\":\"Эпик\"}");
        long a = create(me, "/api/tasks", "{\"title\":\"a\",\"epicId\":" + epic + "}");
        create(me, "/api/tasks", "{\"title\":\"b\",\"status\":\"DONE\",\"epicId\":" + epic + "}");

        call(me, GET, "/api/epics/" + epic, null)
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.done").value(1));

        call(me, POST, "/api/tasks/" + a + "/move", "{\"status\":\"DONE\"}").andExpect(status().isOk());
        call(me, GET, "/api/epics", null).andExpect(jsonPath("$[0].status").value("DONE"));
    }

    @Test
    void deletingEpicDeletesItsTasksAndHistory() throws Exception {
        var me = newUser();
        long epic = create(me, "/api/epics", "{\"title\":\"Эпик\"}");
        long inside = create(me, "/api/tasks", "{\"title\":\"внутри\",\"epicId\":" + epic + "}");
        create(me, "/api/tasks", "{\"title\":\"снаружи\"}");
        call(me, POST, "/api/history", "{\"kind\":\"TASK\",\"id\":" + inside + "}").andExpect(status().isNoContent());

        call(me, DELETE, "/api/epics/" + epic, null).andExpect(status().isNoContent());

        call(me, GET, "/api/tasks", null).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("снаружи"));
        call(me, GET, "/api/history", null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void strangersEpicIsInvisible() throws Exception {
        var owner = newUser();
        var stranger = newUser();
        long epic = create(owner, "/api/epics", "{\"title\":\"Личное\"}");

        call(stranger, GET, "/api/epics", null).andExpect(jsonPath("$", hasSize(0)));
        call(stranger, GET, "/api/epics/" + epic + "/tasks", null).andExpect(status().isNotFound());
        call(stranger, PUT, "/api/epics/" + epic, "{\"title\":\"взлом\"}").andExpect(status().isNotFound());
        call(stranger, DELETE, "/api/epics/" + epic, null).andExpect(status().isNotFound());
        call(stranger, POST, "/api/tasks", "{\"title\":\"x\",\"epicId\":" + epic + "}").andExpect(status().isBadRequest());
    }
}
