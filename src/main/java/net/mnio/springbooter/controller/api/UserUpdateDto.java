package net.mnio.springbooter.controller.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UserUpdateDto {

    @NotBlank
    @Email
    @Size(max = 255)
    private final String email;

    @Size(max = 255)
    private final String name;

    /**
     * Optional, password is not changed if empty.
     */
    private final String password;

    /**
     * Only needed to change the password.
     */
    private final String currentPassword;

    public UserUpdateDto(final String email, final String name, final String password, final String currentPassword) {
        this.email = email;
        this.name = name;
        this.password = password;
        this.currentPassword = currentPassword;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }
}
