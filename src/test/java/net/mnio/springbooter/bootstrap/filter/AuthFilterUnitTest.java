package net.mnio.springbooter.bootstrap.filter;

import net.mnio.springbooter.AbstractUnitTest;
import net.mnio.springbooter.bootstrap.session.PermitAdmin;
import net.mnio.springbooter.bootstrap.session.PermitPublic;
import net.mnio.springbooter.bootstrap.session.UserSessionContext;
import net.mnio.springbooter.controller.error.exceptions.UnauthorizedHttpException;
import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.model.UserSession;
import net.mnio.springbooter.persistence.repositories.UserSessionRepository;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/*
 * Testing permissions and session handling.
 */
public class AuthFilterUnitTest extends AbstractUnitTest {

    private static final String REQUEST_MAPPING_ROOT = "/authFilterTest";
    private static final String REQUEST_MAPPING_PUBLIC = "/public";
    private static final String REQUEST_MAPPING_ADMIN = "/admin";
    private static final String REQUEST_MAPPING_PRIVATE = "/private";
    private final String REQUEST_PARAM_VALUE = "test";
    private final String REQUEST_PARAM = "?echo=" + REQUEST_PARAM_VALUE;

    @Autowired
    private UserSessionRepository userSessionRepository;

    @Autowired
    private AuthFilter authFilter;

    @Test
    public void isPublic() throws Exception {
        mvc.perform(get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_PUBLIC + REQUEST_PARAM))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string(REQUEST_PARAM_VALUE));
        assertNull(UserSessionContext.getSession());
    }

    @Test
    public void isNonPublic() throws Exception {
        mvc.perform(get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_PRIVATE + REQUEST_PARAM))
                .andDo(print())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.name").value(UnauthorizedHttpException.class.getSimpleName()));
        assertNull(UserSessionContext.getSession());
    }

    @Test
    public void isNonPublicWithFakeToken() throws Exception {
        final MockHttpServletRequestBuilder request = get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_PRIVATE + REQUEST_PARAM)
                .header(AuthFilter.HEADER_NAME_SESSION_TOKEN, "something");
        mvc.perform(request)
                .andDo(print())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.name").value(UnauthorizedHttpException.class.getSimpleName()));
        assertNull(UserSessionContext.getSession());
    }

    @Test
    public void isNonPublicWithCorrectToken() throws Exception {
        final UserSession userSession = createSession();

        final MockHttpServletRequestBuilder request = get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_PRIVATE + REQUEST_PARAM)
                .header(AuthFilter.HEADER_NAME_SESSION_TOKEN, userSession.getToken());
        mvc.perform(request)
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string(REQUEST_PARAM_VALUE));

        verify(userSessionRepository, times(1)).findByTokenAndCreatedAfter(eq(userSession.getToken()), any());
        assertNull(UserSessionContext.getSession());
    }

    @Test
    public void isAdminOnly() throws Exception {
        final UserSession userSession = createSession();
        final MockHttpServletRequestBuilder request = get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_ADMIN)
                .header(AuthFilter.HEADER_NAME_SESSION_TOKEN, userSession.getToken());

        mvc.perform(get(REQUEST_MAPPING_ROOT + REQUEST_MAPPING_ADMIN)).andExpect(status().isUnauthorized());
        mvc.perform(request).andExpect(status().isForbidden());

        userSession.getUser().setAdmin(true);
        mvc.perform(request).andExpect(status().isOk());
    }

    @Test
    public void clearsSessionIfRequestFails() {
        final UserSession userSession = createSession();

        final MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_MAPPING_ROOT + REQUEST_MAPPING_PRIVATE);
        request.addHeader(AuthFilter.HEADER_NAME_SESSION_TOKEN, userSession.getToken());
        assertThrows(ServletException.class, () -> authFilter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            assertNotNull(UserSessionContext.getSession());
            throw new ServletException("e.g. broken multipart request");
        }));

        assertNull(UserSessionContext.getSession());
    }

    @Test
    public void unknownIsAdminOnly() throws Exception {
        final UserSession userSession = createSession();
        final MockHttpServletRequestBuilder request = get(REQUEST_MAPPING_ROOT + "/notFound")
                .header(AuthFilter.HEADER_NAME_SESSION_TOKEN, userSession.getToken());

        mvc.perform(get(REQUEST_MAPPING_ROOT + "/notFound")).andExpect(status().isUnauthorized());
        mvc.perform(request).andExpect(status().isForbidden());

        userSession.getUser().setAdmin(true);
        mvc.perform(request).andExpect(status().isNotFound());
    }

    @Test
    public void actuatorIsNotPublic() throws Exception {
        mvc.perform(get("/actuator/mappings")).andExpect(status().isUnauthorized());
    }

    @Test
    public void swaggerIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private UserSession createSession() {
        final UserSession userSession = new UserSession();
        userSession.generateToken();
        userSession.setUser(new User());
        when(userSessionRepository.findByTokenAndCreatedAfter(eq(userSession.getToken()), any())).thenReturn(Optional.of(userSession));
        return userSession;
    }

    @RestController
    @RequestMapping(REQUEST_MAPPING_ROOT)
    private static class PermissionController {

        @PermitPublic
        @RequestMapping(value = REQUEST_MAPPING_PUBLIC, method = RequestMethod.GET)
        public ResponseEntity<String> isPublic(@RequestParam String echo) {
            return ResponseEntity.ok().body(echo);
        }

        @PermitAdmin
        @RequestMapping(value = REQUEST_MAPPING_ADMIN, method = RequestMethod.GET)
        public ResponseEntity<Void> isAdmin() {
            return ResponseEntity.ok().build();
        }

        @RequestMapping(value = REQUEST_MAPPING_PRIVATE, method = RequestMethod.GET)
        public ResponseEntity<String> isPrivate(@RequestParam String echo) {
            return ResponseEntity.ok().body(echo);
        }
    }
}