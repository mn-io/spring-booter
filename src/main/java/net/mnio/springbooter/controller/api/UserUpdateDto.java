package net.mnio.springbooter.controller.api;

public class UserUpdateDto {

    private final String email;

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
