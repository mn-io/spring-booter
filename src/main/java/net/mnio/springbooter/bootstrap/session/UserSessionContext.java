package net.mnio.springbooter.bootstrap.session;

import net.mnio.springbooter.persistence.model.UserSession;

public final class UserSessionContext {

    private static final ThreadLocal<UserSession> instance = new ThreadLocal<>();

    private UserSessionContext() {
    }

    public static void setSession(final UserSession session) {
        instance.set(session);
    }

    public static UserSession getSession() {
        return instance.get();
    }

    public static void clear() {
        instance.remove();
    }
}
