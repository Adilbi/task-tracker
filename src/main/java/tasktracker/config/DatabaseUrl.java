package tasktracker.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Хостинги (Render и похожие) дают адрес базы одной строкой DATABASE_URL вида
 * postgresql://user:password@host:port/database, а JDBC нужны адрес и логин отдельно.
 */
public final class DatabaseUrl {
    private DatabaseUrl() {
    }

    public static Map<String, String> toSpringProperties(String databaseUrl) {
        URI uri = URI.create(databaseUrl);
        String[] login = uri.getRawUserInfo().split(":", 2);
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return Map.of(
                "spring.datasource.url", "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getRawPath() + query,
                "spring.datasource.username", decode(login[0]),
                "spring.datasource.password", decode(login[1]));
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
