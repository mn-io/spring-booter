package net.mnio.springbooter.services.user;

import net.mnio.jConcurrencyOrchestra.InterruptService;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.controller.api.UserUpdateDto;
import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.model.UserSession;
import net.mnio.springbooter.persistence.repositories.UserRepository;
import net.mnio.springbooter.persistence.repositories.UserSessionRepository;
import net.mnio.springbooter.util.security.PasswordUtil;
import net.mnio.springbooter.util.security.RandomUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private static final String HASH_FOR_UNKNOWN_USER = PasswordUtil.hashPasswordWithSalt(RandomUtil.generateToken());

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSessionRepository userSessionRepository;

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

    /**
     * Takes the same time for unknown users, otherwise it would reveal which users exist.
     */
    public Optional<User> authenticate(final String email, final String plaintextPassword) {
        final Optional<User> user = findByEmail(email);
        final String hash = user.map(User::getPassword).orElse(HASH_FOR_UNKNOWN_USER);
        final boolean isCorrect = PasswordUtil.checkPassword(plaintextPassword, hash);
        return user.filter(u -> isCorrect);
    }

    public boolean checkPassword(final User user, final String plaintextPassword) {
        return PasswordUtil.checkPassword(plaintextPassword, user.getPassword());
    }

    /**
     * Changes the password only if a new one is given. In this case all other sessions of the user are destroyed.
     */
    @Transactional
    public User updateUser(final UserSession session, final UserUpdateDto dto) {
        final User updated = save(session.getUser(), dto.getEmail(), dto.getName(), dto.getPassword());
        if (StringUtils.isNotEmpty(dto.getPassword())) {
            userSessionRepository.deleteOtherSessions(updated, session.getId());
        }
        return updated;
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
