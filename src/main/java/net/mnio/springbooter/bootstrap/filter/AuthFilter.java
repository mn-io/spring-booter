package net.mnio.springbooter.bootstrap.filter;

import net.mnio.springbooter.bootstrap.session.PermitAdmin;
import net.mnio.springbooter.bootstrap.session.PermitPublic;
import net.mnio.springbooter.bootstrap.session.UserSessionContext;
import net.mnio.springbooter.controller.error.exceptions.BadRequestMappingException;
import net.mnio.springbooter.controller.error.exceptions.UnauthorizedHttpException;
import net.mnio.springbooter.controller.error.exceptions.UserForbiddenHttpException;
import net.mnio.springbooter.persistence.model.UserSession;
import net.mnio.springbooter.services.user.UserSessionService;
import net.mnio.springbooter.util.log.Log;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.util.Optional;

@Component
@Order(2)
public class AuthFilter implements Filter {

    public static final String HEADER_NAME_SESSION_TOKEN = "X-Session-Token";

    @Log
    private Logger log;

    @Autowired
    private UserSessionService userSessionService;

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Autowired
    private HandlerExceptionResolver handlerExceptionResolver;

    @Override
    public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain) throws IOException, ServletException {
        final HttpServletRequest httpRequest = (HttpServletRequest) request;
        final HttpServletResponse httpResponse = (HttpServletResponse) response;

        final HandlerExecutionChain handler;
        try {
            ServletRequestPathUtils.parseAndCache(httpRequest); // required by getHandler() outside of DispatcherServlet
            handler = requestMappingHandlerMapping.getHandler(httpRequest);
        } catch (final Exception e) {
            log.error("Error due to request mapping", e);
            handlerExceptionResolver.resolveException(httpRequest, httpResponse, null, new BadRequestMappingException());
            return;
        }

        if (isSwagger(httpRequest) || hasAnnotation(handler, PermitPublic.class)) {
            chain.doFilter(httpRequest, httpResponse);
            return;
        }

        final String sessionToken = httpRequest.getHeader(HEADER_NAME_SESSION_TOKEN);
        if (StringUtils.isEmpty(sessionToken)) {
            handlerExceptionResolver.resolveException(httpRequest, httpResponse, null, new UnauthorizedHttpException());
            return;
        }

        try {
            final Optional<UserSession> userSession = userSessionService.findValidSession(sessionToken);
            if (userSession.isEmpty()) {
                handlerExceptionResolver.resolveException(httpRequest, httpResponse, null, new UnauthorizedHttpException());
                return;
            }
            UserSessionContext.setSession(userSession.get());

            if (isAdminOnly(handler) && !userSession.get().getUser().isAdmin()) {
                handlerExceptionResolver.resolveException(httpRequest, httpResponse, null, new UserForbiddenHttpException());
                return;
            }

            chain.doFilter(httpRequest, httpResponse);
        } finally {
            // threads are reused, the session must never be left behind
            UserSessionContext.clear();
        }
    }

    /**
     * Uses the same path as the handler mapping, therefore it cannot be tricked by e.g. encoded characters.
     */
    private static boolean isSwagger(final HttpServletRequest request) {
        final String path = ServletRequestPathUtils.getParsedRequestPath(request).pathWithinApplication().value();
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }

    /**
     * Everything which is not mapped by a controller, e.g. actuator, is considered as internal.
     */
    private static boolean isAdminOnly(final HandlerExecutionChain handler) {
        return handler == null || hasAnnotation(handler, PermitAdmin.class);
    }

    private static boolean hasAnnotation(final HandlerExecutionChain handler, final Class<? extends Annotation> annotation) {
        return handler != null && ((HandlerMethod) handler.getHandler()).hasMethodAnnotation(annotation);
    }
}
