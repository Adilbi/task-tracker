package tasktracker.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseUrlTest {

    @Test
    void splitsHostingUrlAndAddsDefaultPort() {
        var p = DatabaseUrl.toSpringProperties("postgresql://tracker:p%40ss+1@db-host/tasks");
        assertEquals("jdbc:postgresql://db-host:5432/tasks", p.get("spring.datasource.url"));
        assertEquals("tracker", p.get("spring.datasource.username"));
        assertEquals("p@ss+1", p.get("spring.datasource.password"));
    }

    @Test
    void keepsPortAndParameters() {
        var p = DatabaseUrl.toSpringProperties("postgres://u:p@h:6543/d?sslmode=require");
        assertEquals("jdbc:postgresql://h:6543/d?sslmode=require", p.get("spring.datasource.url"));
    }
}
