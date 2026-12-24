package tasktracker.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Отправка писем через HTTPS API Brevo: бесплатный Render блокирует порты SMTP. */
@Component
public class MailSender {
    private final RestClient client;
    private final String apiKey;
    private final String from;

    public MailSender(@Value("${tasktracker.mail.url}") String url,
                      @Value("${tasktracker.mail.api-key}") String apiKey,
                      @Value("${tasktracker.mail.from}") String from) {
        JdkClientHttpRequestFactory http = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        http.setReadTimeout(Duration.ofSeconds(15));
        this.client = RestClient.builder().requestFactory(http).baseUrl(url).build();
        this.apiKey = apiKey.strip();
        this.from = from.strip();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !from.isEmpty();
    }

    public void send(String to, String subject, String text, String html) {
        client.post().uri("/v3/smtp/email")
                .header("api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "sender", Map.of("name", "Трекер задач", "email", from),
                        "to", List.of(Map.of("email", to)),
                        "subject", subject,
                        "textContent", text,
                        "htmlContent", html))
                .retrieve()
                .toBodilessEntity();
    }
}
