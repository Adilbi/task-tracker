package tasktracker.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AccountDtos {
    private AccountDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Укажите имя") @Size(max = 80, message = "Имя не длиннее 80 символов") String name,
            @NotBlank(message = "Укажите почту") @Email(message = "Проверьте адрес почты")
            @Size(max = 254, message = "Слишком длинный адрес") String email,
            @NotNull(message = "Укажите пароль")
            @Size(min = 8, max = 72, message = "Пароль: от 8 до 72 символов") String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Укажите почту") @Size(max = 254, message = "Слишком длинный адрес") String email,
            @NotBlank(message = "Укажите пароль") @Size(max = 72, message = "Слишком длинный пароль") String password) {
    }

    public record RenameRequest(
            @NotBlank(message = "Укажите имя") @Size(max = 80, message = "Имя не длиннее 80 символов") String name) {
    }

    public record PasswordRequest(
            @NotBlank(message = "Укажите текущий пароль") String currentPassword,
            @NotNull(message = "Укажите новый пароль")
            @Size(min = 8, max = 72, message = "Пароль: от 8 до 72 символов") String newPassword) {
    }

    public record ForgotRequest(
            @NotBlank(message = "Укажите почту") @Email(message = "Проверьте адрес почты")
            @Size(max = 254, message = "Слишком длинный адрес") String email) {
    }

    public record ResetRequest(
            @NotBlank(message = "Откройте ссылку из письма ещё раз") @Size(max = 100, message = "Неверная ссылка") String token,
            @NotNull(message = "Укажите новый пароль")
            @Size(min = 8, max = 72, message = "Пароль: от 8 до 72 символов") String newPassword) {
    }

    public record Features(boolean passwordReset) {
    }

    public record DeleteRequest(@NotBlank(message = "Укажите пароль") String password) {
    }

    public record AccountView(long id, String name, String email) {
        static AccountView of(AppUser user) {
            return new AccountView(user.getId(), user.getName(), user.getEmail());
        }
    }
}
