package net.mnio.springbooter.controller;

import net.mnio.springbooter.AbstractIntegrationTest;
import net.mnio.springbooter.bootstrap.filter.AuthFilter;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.controller.api.UserLoginDto;
import net.mnio.springbooter.controller.api.UserUpdateDto;
import net.mnio.springbooter.persistence.repositories.UserRepository;
import net.mnio.springbooter.persistence.repositories.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/*
 * Testing business use cases end to end.
 */
public class UserUseCaseIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSessionRepository userSessionRepository;

    @Test
    public void createNewUserForLoginWithUpdateAndLogoutHappyPath() throws Exception {
        final long userCountBefore = userRepository.count();
        final long sessionCountBefore = userSessionRepository.count();

        final UserCreateDto createDto = new UserCreateDto("test1@test.com", "TestiMcTestFace", "password");

        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        util.doAndVerifySignUp(createDto);

        final UserLoginDto loginDto = new UserLoginDto(createDto.getEmail(), createDto.getPassword());
        final String sessionToken = util.doAndVerifyLoginSession(loginDto);

        assertEquals(userCountBefore + 1, userRepository.count());
        assertEquals(sessionCountBefore + 1, userSessionRepository.count());

        util.doAndVerifyGetUser(sessionToken, createDto.getName(), createDto.getEmail());
        final UserUpdateDto updateDto = new UserUpdateDto("test2@test.com", "New Name", "new password", createDto.getPassword());
        util.doAndVerifyUpdateUser(sessionToken, updateDto);
        util.doAndVerifyGetUser(sessionToken, updateDto.getName(), updateDto.getEmail());
        util.doAndVerifyLogoutSession(sessionToken);

        assertEquals(userCountBefore + 1, userRepository.count());
        assertEquals(sessionCountBefore, userSessionRepository.count());
    }

    @Test
    public void onlyAdminsListUsers() throws Exception {
        final UserCreateDto createDto = new UserCreateDto("test1@test.com", "TestiMcTestFace", "password");
        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        util.doAndVerifySignUp(createDto);
        final String userToken = util.doAndVerifyLoginSession(new UserLoginDto(createDto.getEmail(), createDto.getPassword()));
        final String adminToken = util.doAndVerifyLoginSession(new UserLoginDto("alice@alice.com", "alice"));

        mvc.perform(get("/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/users").header(AuthFilter.HEADER_NAME_SESSION_TOKEN, userToken)).andExpect(status().isForbidden());
        mvc.perform(get("/users").header(AuthFilter.HEADER_NAME_SESSION_TOKEN, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    public void passwordChangeNeedsCurrentPassword() throws Exception {
        final UserCreateDto createDto = new UserCreateDto("test1@test.com", "TestiMcTestFace", "password");
        final UserLoginDto loginDto = new UserLoginDto(createDto.getEmail(), createDto.getPassword());
        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        util.doAndVerifySignUp(createDto);
        final String sessionToken = util.doAndVerifyLoginSession(loginDto);

        util.doUpdateUser(sessionToken, new UserUpdateDto(createDto.getEmail(), "name", "new password", null)).andExpect(status().isForbidden());
        util.doUpdateUser(sessionToken, new UserUpdateDto(createDto.getEmail(), "name", "new password", "wrong")).andExpect(status().isForbidden());
        util.doAndVerifyLoginSession(loginDto);

        util.doAndVerifyUpdateUser(sessionToken, new UserUpdateDto(createDto.getEmail(), "name only", null, null));
        util.doAndVerifyLoginSession(loginDto);

        util.doAndVerifyUpdateUser(sessionToken, new UserUpdateDto(createDto.getEmail(), "name", "new password", createDto.getPassword()));
        util.doAndVerifyLoginSession(new UserLoginDto(createDto.getEmail(), "new password"));
    }

    @Test
    public void deleteUserWithOpenSessions() throws Exception {
        final long userCountBefore = userRepository.count();
        final long sessionCountBefore = userSessionRepository.count();

        final UserCreateDto createDto = new UserCreateDto("test1@test.com", "TestiMcTestFace", "password");

        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        util.doAndVerifySignUp(createDto);

        final UserLoginDto loginDto = new UserLoginDto(createDto.getEmail(), createDto.getPassword());

        final String sessionToken = util.doAndVerifyLoginSession(loginDto);
        util.doAndVerifyLoginSession(loginDto);
        util.doAndVerifyLoginSession(loginDto);

        assertEquals(userCountBefore + 1, userRepository.count());

        util.doAndVerifyDeleteUser(sessionToken);

        assertEquals(userCountBefore, userRepository.count());
        assertEquals(sessionCountBefore, userSessionRepository.count());
    }

    @Test
    public void sessionsReturnWithDifferentIds() throws Exception {
        final long sessionCountBefore = userSessionRepository.count();

        final UserCreateDto createDto = new UserCreateDto("test1@test.com", "TestiMcTestFace", "password");

        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        util.doAndVerifySignUp(createDto);

        final UserLoginDto loginDto = new UserLoginDto(createDto.getEmail(), createDto.getPassword());

        final int maxSessions = 5;
        final Set<String> tokens = new HashSet<>(maxSessions);
        for (int i = 0; i < maxSessions; i++) {
            final String sessionToken = util.doAndVerifyLoginSession(loginDto);
            assertFalse(tokens.contains(sessionToken));
            tokens.add(sessionToken);
        }

        assertEquals(sessionCountBefore + maxSessions, userSessionRepository.count());
    }
}