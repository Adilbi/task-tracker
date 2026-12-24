package tasktracker.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tasktracker.account.AccountDtos.AccountView;
import tasktracker.account.AccountDtos.DeleteRequest;
import tasktracker.account.AccountDtos.LoginRequest;
import tasktracker.account.AccountDtos.PasswordRequest;
import tasktracker.account.AccountDtos.RegisterRequest;
import tasktracker.account.AccountDtos.RenameRequest;
import tasktracker.common.ApiException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository;
    private final AttemptLimiter limiter;
    private final FindByIndexNameSessionRepository<?> sessions;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountView register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        limiter.hit("register:" + request.getRemoteAddr(), 20);
        accounts.register(body);
        return signIn(body.email(), body.password(), request, response);
    }

    @PostMapping("/login")
    public AccountView login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ipKey = "login:" + request.getRemoteAddr();
        String accountKey = ipKey + ":" + AccountService.normalizeEmail(body.email());
        limiter.hit(ipKey, 100);
        limiter.hit(accountKey, 10);
        try {
            AccountView account = signIn(body.email(), body.password(), request, response);
            limiter.reset(accountKey);
            return account;
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Неверная почта или пароль");
        }
    }

    @GetMapping("/me")
    public AccountView me(@CurrentUserId long userId) {
        return accounts.get(userId);
    }

    @PutMapping("/me")
    public AccountView rename(@CurrentUserId long userId, @Valid @RequestBody RenameRequest body) {
        return accounts.rename(userId, body.name());
    }

    /** После смены пароля все остальные устройства выходят из аккаунта. */
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@CurrentUserId long userId, @Valid @RequestBody PasswordRequest body, HttpSession session) {
        limiter.hit("password:" + userId, 10);
        accounts.changePassword(userId, body.currentPassword(), body.newPassword());
        closeSessions(userId, session.getId());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId long userId, @Valid @RequestBody DeleteRequest body, HttpSession session) {
        limiter.hit("password:" + userId, 10);
        accounts.delete(userId, body.password());
        closeSessions(userId, session.getId());
        session.invalidate();
        SecurityContextHolder.clearContext();
    }

    private void closeSessions(long userId, String keepId) {
        sessions.findByPrincipalName(String.valueOf(userId)).keySet().stream()
                .filter(id -> !id.equals(keepId))
                .forEach(sessions::deleteById);
    }

    private AccountView signIn(String email, String password, HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        if (request.getSession(false) != null) {
            request.changeSessionId(); // защита от фиксации сессии
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return accounts.get(((AccountPrincipal) authentication.getPrincipal()).id());
    }
}
