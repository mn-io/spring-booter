package net.mnio.springbooter.services.user;

import net.mnio.jConcurrencyOrchestra.InterruptService;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.controller.api.UserUpdateDto;
import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.repositories.UserRepository;
import net.mnio.springbooter.util.security.PasswordUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InterruptService interruptService;

    public Page<User> findAll(final Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public Optional<User> findByEmail(final String email) {
        return userRepository.findByEmail(email.toLowerCase());
    }

    public User createUser(final UserCreateDto dto) {
        if (StringUtils.isEmpty(dto.getPassword())) {
            throw new IllegalArgumentException("password must not be empty");
        }

        return save(new User(), dto.getEmail(), dto.getName(), dto.getPassword());
    }

    public boolean checkPassword(final User user, final String plaintextPassword) {
        return PasswordUtil.checkPassword(plaintextPassword, user.getPassword());
    }

    /**
     * Changes the password only if a new one is given.
     */
    public User updateUser(final User user, final UserUpdateDto dto) {
        return save(user, dto.getEmail(), dto.getName(), dto.getPassword());
    }

    private User save(final User user, final String email, final String name, final String newPassword) {
        user.setEmail(StringUtils.stripToEmpty(email).toLowerCase());
        user.setName(StringUtils.stripToEmpty(name));

        if (StringUtils.isEmpty(user.getEmail())) {
            throw new IllegalArgumentException("e-mail must not be empty");
        }

        if (StringUtils.isNotEmpty(newPassword)) {
            user.setPassword(PasswordUtil.hashPasswordWithSalt(newPassword));
        }

        interruptService.interrupt(String.format("Before saving user '%s'", user.getName()));
        return userRepository.save(user);
    }

    public void delete(final User user) {
        if (user == null) {
            return;
        }
        userRepository.delete(user);
    }
}
