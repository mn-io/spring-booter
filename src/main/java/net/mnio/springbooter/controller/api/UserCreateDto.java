package net.mnio.springbooter.controller.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class UserCreateDto {

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotEmpty
    private String password;

    @Size(max = 255)
    private String name;

    public UserCreateDto(final String email, final String name, final String password) {
        this.email = email;
        this.password = password;
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }
}