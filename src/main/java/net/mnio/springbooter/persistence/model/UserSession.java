package net.mnio.springbooter.persistence.model;

import net.mnio.springbooter.util.security.RandomUtil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class UserSession extends AbstractEntity {

    @Column(unique = true, nullable = false)
    private String token;

    @ManyToOne
    @JoinColumn(nullable = false)
    private User user;

    public String getToken() {
        return token;
    }

    public void generateToken() {
        this.token = RandomUtil.generateToken();
    }

    public User getUser() {
        return user;
    }

    public void setUser(final User user) {
        this.user = user;
    }
}
