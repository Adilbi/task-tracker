package tasktracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import tasktracker.config.DatabaseUrl;

@SpringBootApplication
public class TaskTrackerApplication {

    public static void main(String[] args) {
        String databaseUrl = System.getenv("DATABASE_URL");
        if (databaseUrl != null && !databaseUrl.isBlank()) {
            DatabaseUrl.toSpringProperties(databaseUrl).forEach(System::setProperty);
        }
        SpringApplication.run(TaskTrackerApplication.class, args);
    }
}
