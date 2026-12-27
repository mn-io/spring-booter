package net.mnio.springbooter.persistence.model;

import org.apache.commons.lang3.StringUtils;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"email"}),
})
public class User extends AbstractEntity {

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    private String name;

    @Column(nullable = false)
    private boolean admin;

    public String getEmail() {
        return email;
    }

    public void setEmail(final String email) {
        this.email = StringUtils.lowerCase(StringUtils.strip(email));
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(final String pwdHash) {
        this.password = pwdHash;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(final boolean admin) {
        this.admin = admin;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
