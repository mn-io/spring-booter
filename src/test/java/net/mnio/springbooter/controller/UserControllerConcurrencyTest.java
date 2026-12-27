package net.mnio.springbooter.controller;

import net.mnio.jConcurrencyOrchestra.test.Task;
import net.mnio.springbooter.AbstractConcurrencyTest;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.controller.api.UserLoginDto;
import net.mnio.springbooter.controller.api.UserUpdateDto;
import net.mnio.springbooter.persistence.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static net.mnio.jConcurrencyOrchestra.test.Step.finish;
import static net.mnio.jConcurrencyOrchestra.test.Step.until;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class UserControllerConcurrencyTest extends AbstractConcurrencyTest {

    private final UserCreateDto createDto = new UserCreateDto("test1@test.com", "created", "password");

    private final UserLoginDto loginDto = new UserLoginDto(createDto.getEmail(), createDto.getPassword());

    @Test
    public void updateUserTwice() throws Exception {
        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        final Task signUp = () -> util.doAndVerifySignUp(createDto);
        final Task update1 = () -> updateWithConflict(util, "update1");
        final Task update2 = () -> util.doAndVerifyUpdateUser(util.doAndVerifyLoginSession(loginDto), updateDto("update2"));

        assertTrue(orchestra.start(
                finish(signUp),
                until(update1, BEFORE_SAVE), // has loaded the user, but not saved yet
                finish(update2),             // changes the user in the meantime
                finish(update1)              // must not overwrite the other change
        ));

        final User user = userRepository.findByEmail(createDto.getEmail()).orElseThrow();
        assertEquals("update2", user.getName());
        assertEquals(1, user.getVersion());
    }

    @Test
    public void deleteUserWhileUpdating() throws Exception {
        final UserControllerUtilWrapper util = new UserControllerUtilWrapper(mvc, mapper);
        final Task signUp = () -> util.doAndVerifySignUp(createDto);
        final Task update = () -> updateWithConflict(util, "update");
        final Task delete = () -> util.doAndVerifyDeleteUser(util.doAndVerifyLoginSession(loginDto));

        assertTrue(orchestra.start(
                finish(signUp),
                until(update, BEFORE_SAVE),
                finish(delete),
                finish(update) // must not create the user again
        ));

        assertTrue(userRepository.findByEmail(createDto.getEmail()).isEmpty());
    }

    private void updateWithConflict(final UserControllerUtilWrapper util, final String name) throws Exception {
        util.doUpdateUser(util.doAndVerifyLoginSession(loginDto), updateDto(name))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.name").value(ObjectOptimisticLockingFailureException.class.getSimpleName()));
    }

    private UserUpdateDto updateDto(final String name) {
        return new UserUpdateDto(createDto.getEmail(), name, null, null);
    }
}
