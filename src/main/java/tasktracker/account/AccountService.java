package tasktracker.account;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tasktracker.account.AccountDtos.AccountView;
import tasktracker.account.AccountDtos.RegisterRequest;
import tasktracker.common.ApiException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountService implements UserDetailsService {
    private static final int BCRYPT_MAX_BYTES = 72;

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(normalizeEmail(email))
                .map(user -> new AccountPrincipal(user.getId(), user.getPasswordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("not found"));
    }

    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        ApiException taken = new ApiException(HttpStatus.CONFLICT, "Эта почта уже зарегистрирована");
        if (users.existsByEmail(email)) {
            throw taken;
        }
        try {
            users.saveAndFlush(new AppUser(email, request.name().strip(), hash(request.password())));
        } catch (DataIntegrityViolationException e) {
            throw taken; // два одновременных запроса с одной почтой
        }
    }

    public AccountView get(long id) {
        return AccountView.of(find(id));
    }

    @Transactional
    public AccountView rename(long id, String name) {
        AppUser user = find(id);
        user.setName(name.strip());
        return AccountView.of(user);
    }

    @Transactional
    public void changePassword(long id, String current, String next) {
        AppUser user = find(id);
        requirePassword(user, current);
        setPassword(id, next);
    }

    @Transactional
    public void setPassword(long id, String password) {
        find(id).setPasswordHash(hash(password));
        users.cancelPasswordReset(id);
    }

    @Transactional
    public void delete(long id, String password) {
        AppUser user = find(id);
        requirePassword(user, password);
        users.delete(user);
    }

    private AppUser find(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Аккаунт не найден"));
    }

    private void requirePassword(AppUser user, String password) {
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw ApiException.badRequest("Неверный текущий пароль");
        }
    }

    private String hash(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw ApiException.badRequest("Пароль слишком длинный: до 72 латинских или 36 русских букв");
        }
        return encoder.encode(password);
    }
}
