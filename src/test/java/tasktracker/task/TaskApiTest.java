package tasktracker.task;

import org.junit.jupiter.api.Test;
import tasktracker.ApiTest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskApiTest extends ApiTest {

    @Test
    void createReadUpdateDelete() throws Exception {
        var me = newUser();
        long epic = create(me, "/api/epics", "{\"title\":\"Эпик\"}");
        long id = create(me, "/api/tasks", "{\"title\":\" Купить, \\\"хлеб\\\" \",\"description\":\"a\\nb\",\"epicId\":" + epic + "}");

        call(me, GET, "/api/tasks/" + id, null)
                .andExpect(jsonPath("$.title").value("Купить, \"хлеб\"")).andExpect(jsonPath("$.description").value("a\nb"))
                .andExpect(jsonPath("$.status").value("NEW")).andExpect(jsonPath("$.priority").value("MEDIUM"));

        call(me, PUT, "/api/tasks/" + id, "{\"title\":\"Новое\",\"priority\":\"HIGH\",\"dueDate\":\"2027-01-15\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.dueDate").value("2027-01-15"))
                .andExpect(jsonPath("$.epicId").value(nullValue()));

        call(me, DELETE, "/api/tasks/" + id, null).andExpect(status().isNoContent());
        call(me, GET, "/api/tasks/" + id, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Задача не найдена"));
    }

    @Test
    void moveReordersAndChangesColumn() throws Exception {
        var me = newUser();
        long a = create(me, "/api/tasks", "{\"title\":\"a\"}");
        long b = create(me, "/api/tasks", "{\"title\":\"b\"}");
        long c = create(me, "/api/tasks", "{\"title\":\"c\"}");
        long d = create(me, "/api/tasks", "{\"title\":\"d\",\"status\":\"DONE\"}");

        call(me, POST, "/api/tasks/" + c + "/move", "{\"status\":\"NEW\",\"beforeId\":" + a + "}").andExpect(status().isOk());
        call(me, GET, "/api/tasks?status=NEW", null).andExpect(jsonPath("$[*].title", contains("c", "a", "b")));

        call(me, POST, "/api/tasks/" + a + "/move", "{\"status\":\"DONE\",\"beforeId\":" + d + "}").andExpect(status().isOk());
        call(me, POST, "/api/tasks/" + b + "/move", "{\"status\":\"DONE\"}").andExpect(status().isOk());
        call(me, GET, "/api/tasks?status=DONE", null).andExpect(jsonPath("$[*].title", contains("a", "d", "b")));
    }

    @Test
    void filtersAndSearchTreatWildcardsLiterally() throws Exception {
        var me = newUser();
        create(me, "/api/tasks", "{\"title\":\"Отчёт 100%\",\"priority\":\"HIGH\"}");
        create(me, "/api/tasks", "{\"title\":\"Письмо\"}");

        call(me, GET, "/api/tasks?q=отчёт", null).andExpect(jsonPath("$", hasSize(1)));
        call(me, GET, "/api/tasks?q=%", null).andExpect(jsonPath("$", hasSize(1)));
        call(me, GET, "/api/tasks?priority=HIGH", null).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidInputIsRejectedWithMessage() throws Exception {
        var me = newUser();
        call(me, POST, "/api/tasks", "{\"title\":\"  \"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Введите название"));
        call(me, POST, "/api/tasks", "{\"title\":\"x\",\"status\":\"НЕТ\"}").andExpect(status().isBadRequest());
        call(me, GET, "/api/tasks?status=НЕТ", null).andExpect(status().isBadRequest());
    }

    @Test
    void strangersTaskIsInvisible() throws Exception {
        long id = create(newUser(), "/api/tasks", "{\"title\":\"Личное\"}");
        var stranger = newUser();
        call(stranger, GET, "/api/tasks/" + id, null).andExpect(status().isNotFound());
        call(stranger, PUT, "/api/tasks/" + id, "{\"title\":\"x\"}").andExpect(status().isNotFound());
        call(stranger, POST, "/api/tasks/" + id + "/move", "{\"status\":\"DONE\"}").andExpect(status().isNotFound());
        call(stranger, DELETE, "/api/tasks/" + id, null).andExpect(status().isNotFound());
        call(stranger, POST, "/api/history", "{\"kind\":\"TASK\",\"id\":" + id + "}").andExpect(status().isNotFound());
    }
}
