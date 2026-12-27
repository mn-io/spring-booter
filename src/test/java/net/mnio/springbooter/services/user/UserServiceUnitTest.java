package net.mnio.springbooter.services.user;

import net.mnio.springbooter.AbstractUnitTest;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.repositories.UserRepository;
import net.mnio.springbooter.persistence.repositories.UserSessionRepository;
import net.mnio.springbooter.util.security.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserServiceUnitTest extends AbstractUnitTest {

    @Autowired
    UserSessionRepository userSessionRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserService userService;

    @Test
    public void createUserHappyPath() {
        final UserCreateDto dto = new UserCreateDto("email", "name", "password");
        final User expectedUser = new User();
        when(userRepository.save(any(User.class))).thenReturn(expectedUser);

        final User actualUser = userService.createUser(dto);

        final ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(dto.getEmail(), captor.getValue().getEmail());
        assertEquals(dto.getName(), captor.getValue().getName());
        assertTrue(PasswordUtil.checkPassword(dto.getPassword(), captor.getValue().getPassword()));

        assertEquals(actualUser, expectedUser);
    }

    @Test
    public void createUserWithFixedEmail() {
        final UserCreateDto dto = new UserCreateDto(" EMail ", "", "password");

        userService.createUser(dto);

        final ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(dto.getEmail().toLowerCase().trim(), captor.getValue().getEmail());
    }

    @Test
    public void dontCreateUserWithEmptyEmail() {
        final UserCreateDto dto = new UserCreateDto("", "", "password");
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(dto));
    }

    @Test
    public void dontCreateUserWithEmptyPassword() {
        final UserCreateDto dto = new UserCreateDto("email", "", "");
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(dto));
    }

    @Test
    public void authenticateChecksPasswordForUnknownUserToo() {
        final User user = new User();
        user.setPassword(PasswordUtil.hashPasswordWithSalt("password"));
        when(userRepository.findByEmail("known")).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("unknown")).thenReturn(Optional.empty());

        assertEquals(Optional.of(user), userService.authenticate("known", "password"));
        assertEquals(Optional.empty(), userService.authenticate("known", "wrong"));

        try (MockedStatic<PasswordUtil> passwordUtil = mockStatic(PasswordUtil.class, CALLS_REAL_METHODS)) {
            assertEquals(Optional.empty(), userService.authenticate("unknown", "password"));
            passwordUtil.verify(() -> PasswordUtil.checkPassword(eq("password"), startsWith("$shiro2$argon2id$")));
        }
    }

    @Test
    public void checkPasswordCorrect() {
        final User user = new User();
        final String plaintextPassword = "password";
        user.setPassword(PasswordUtil.hashPasswordWithSalt(plaintextPassword));

        assertTrue(userService.checkPassword(user, plaintextPassword));
        assertFalse(userService.checkPassword(user, "not correct"));
        assertFalse(userService.checkPassword(user, ""));
        assertFalse(userService.checkPassword(user, null));
    }
}