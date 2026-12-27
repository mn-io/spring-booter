package net.mnio.springbooter.persistence.repositories;

import net.mnio.springbooter.persistence.model.User;
import net.mnio.springbooter.persistence.model.UserSession;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Optional;

public interface UserSessionRepository extends AbstractRepository<UserSession> {

    Optional<UserSession> findByTokenAndCreatedAfter(final String token, final Date created);

    @Transactional
    @Modifying
    @Query("delete from UserSession s where s.id = :id")
    void deleteSession(final String id);

    @Transactional
    @Modifying
    @Query("delete from UserSession s where s.created <= :created")
    void deleteCreatedUntil(final Date created);

    @Transactional
    @Modifying
    @Query("delete from UserSession s where s.user = :user and s.id <> :sessionId")
    void deleteOtherSessions(final User user, final String sessionId);
}
