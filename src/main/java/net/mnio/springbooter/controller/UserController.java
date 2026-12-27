package net.mnio.springbooter.controller;

import net.mnio.springbooter.bootstrap.session.PermitAdmin;
import net.mnio.springbooter.bootstrap.session.PermitPublic;
import net.mnio.springbooter.bootstrap.session.UserSessionContext;
import net.mnio.springbooter.controller.api.UserCreateDto;
import net.mnio.springbooter.controller.api.UserDto;
import net.mnio.springbooter.controller.api.UserUpdateDto;
import net.mnio.springbooter.controller.error.exceptions.UserForbiddenHttpException;
import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.model.UserSession;
import net.mnio.springbooter.services.user.UserService;
import jakarta.validation.Valid;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PermitPublic
    @RequestMapping(method = RequestMethod.POST)
    public ResponseEntity<UserDto> signUp(@Valid @RequestBody final UserCreateDto dto) {
        final User user = userService.createUser(dto);
        return ResponseEntity.ok(UserDto.build(user));
    }

    @PermitAdmin
    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<Page<UserDto>> listAll(final Pageable pageable) {
        final Page<User> page = userService.findAll(pageable);
        return ResponseEntity.ok(page.map(UserDto::build));
    }

    @RequestMapping(value = "/me", method = RequestMethod.PUT)
    public ResponseEntity<UserDto> updateMe(@Valid @RequestBody final UserUpdateDto dto) {
        final UserSession session = UserSessionContext.getSession();
        final boolean isPasswordChange = StringUtils.isNotEmpty(dto.getPassword());
        if (isPasswordChange && !userService.checkPassword(session.getUser(), dto.getCurrentPassword())) {
            throw new UserForbiddenHttpException();
        }

        final User updated = userService.updateUser(session, dto);
        return ResponseEntity.ok(UserDto.build(updated));
    }

    @RequestMapping(value = "/me", method = RequestMethod.GET)
    public ResponseEntity<UserDto> getMe() {
        final User user = UserSessionContext.getSession().getUser();
        return ResponseEntity.ok().body(UserDto.build(user));
    }

    @RequestMapping(value = "/me", method = RequestMethod.DELETE)
    public void deleteMe() {
        final User user = UserSessionContext.getSession().getUser();
        userService.delete(user);
    }
}
