package net.mnio.springbooter.services.user;

import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.model.UserSession;
import net.mnio.springbooter.persistence.repositories.UserSessionRepository;
import net.mnio.springbooter.util.log.Log;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

@Service
public class UserSessionService {

    @Log
    private Logger log;

    @Autowired
    private UserSessionRepository userSessionRepository;

    @Value("${application.session.maxAgeInHours}")
    private long maxAgeInHours;

    public Optional<UserSession> findValidSession(final String token) {
        return userSessionRepository.findByTokenAndCreatedAfter(token, oldestValidDate());
    }

    private Date oldestValidDate() {
        return Date.from(Instant.now().minus(maxAgeInHours, ChronoUnit.HOURS));
    }

    public UserSession createSession(final User user) {
        userSessionRepository.deleteCreatedUntil(oldestValidDate());

        final UserSession session = new UserSession();
        session.setUser(user);
        session.generateToken();

        final UserSession saved = userSessionRepository.save(session);
        log.debug("Session created for user {}", user.getEmail());
        return saved;
    }

    /**
     * Does nothing if session is already destroyed, e.g. by a logout at the same time.
     */
    public void destroySession(final UserSession session) {
        userSessionRepository.deleteSession(session.getId());
        log.debug("Session destroyed for user {}", session.getUser().getEmail());
    }
}
