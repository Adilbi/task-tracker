package tasktracker.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tasktracker.common.ApiException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Одноразовая ссылка для сброса пароля. Новая ссылка отменяет предыдущую. */
@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final int LIFETIME_MINUTES = 30;

    private final SecureRandom random = new SecureRandom();
    private final AppUserRepository users;
    private final AccountService accounts;
    private final MailSender mail;
    private final JdbcClient jdbc;
    private final String publicUrl;

    public PasswordResetService(AppUserRepository users, AccountService accounts, MailSender mail, JdbcClient jdbc,
                                @Value("${tasktracker.public-url}") String publicUrl) {
        this.users = users;
        this.accounts = accounts;
        this.mail = mail;
        this.jdbc = jdbc;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    public boolean isAvailable() {
        return mail.isConfigured();
    }

    /** Работает в фоне, чтобы по времени ответа нельзя было узнать, есть ли такой аккаунт. */
    public void sendLink(String email) {
        Thread.startVirtualThread(() -> {
            try {
                users.findByEmail(AccountService.normalizeEmail(email)).ifPresent(this::createAndSend);
            } catch (RuntimeException e) {
                log.error("Письмо для сброса пароля не отправлено: {}", e.getMessage());
            }
        });
    }

    private void createAndSend(AppUser user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.sql("""
                        INSERT INTO password_resets (user_id, token_hash, expires_at)
                        VALUES (:user, :hash, now() + make_interval(mins => :minutes))
                        ON CONFLICT (user_id) DO UPDATE
                        SET token_hash = excluded.token_hash, expires_at = excluded.expires_at
                        """)
                .param("user", user.getId()).param("hash", hash(token)).param("minutes", LIFETIME_MINUTES).update();

        // Ключ стоит после #, поэтому не попадает в журналы серверов
        String link = publicUrl + "/reset#" + token;
        mail.send(user.getEmail(), "Новый пароль для трекера задач",
                """
                Чтобы задать новый пароль, откройте ссылку:
                %s

                Она действует %d минут и сработает один раз. Если вы не просили сменить пароль, просто удалите это письмо.
                """.formatted(link, LIFETIME_MINUTES),
                """
                <div style="font:16px/1.5 sans-serif;color:#352a2c">
                <p>Чтобы задать новый пароль, нажмите кнопку:</p>
                <p><a href="%1$s" style="display:inline-block;padding:12px 20px;border-radius:12px;background:#8a3b52;color:#fff;text-decoration:none">Задать новый пароль</a></p>
                <p>Если кнопка не работает, откройте ссылку: <br>%1$s</p>
                <p>Ссылка действует %2$d минут и сработает один раз. Если вы не просили сменить пароль, просто удалите это письмо.</p>
                </div>
                """.formatted(link, LIFETIME_MINUTES));
    }

    /** Возвращает id пользователя. Если новый пароль не подошёл, ссылка остаётся рабочей. */
    @Transactional
    public long reset(String token, String newPassword) {
        long userId = jdbc.sql("DELETE FROM password_resets WHERE token_hash = :hash AND expires_at > now() RETURNING user_id")
                .param("hash", hash(token)).query(Long.class).optional()
                .orElseThrow(() -> ApiException.badRequest("Ссылка устарела или уже использована. Запросите новую"));
        accounts.setPassword(userId, newPassword);
        return userId;
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
