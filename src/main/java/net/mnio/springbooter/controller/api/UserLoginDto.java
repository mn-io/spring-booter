package net.mnio.springbooter.controller.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public class UserLoginDto {

    @NotBlank
    private String email;

    @NotEmpty
    private String password;

    public UserLoginDto(final String email, final String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}

