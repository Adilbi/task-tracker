package tasktracker.account;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** То, что лежит в сессии: только id. Хеш пароля стирается сразу после входа. */
public class AccountPrincipal implements UserDetails, CredentialsContainer {
    private static final long serialVersionUID = 1L;

    private final long id;
    private String passwordHash;

    public AccountPrincipal(long id, String passwordHash) {
        this.id = id;
        this.passwordHash = passwordHash;
    }

    public long id() {
        return id;
    }

    @Override
    public String getUsername() {
        return String.valueOf(id);
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }
}
