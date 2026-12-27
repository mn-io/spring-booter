package net.mnio.springbooter.controller.error;

import net.mnio.springbooter.controller.api.ExceptionDto;
import net.mnio.springbooter.controller.error.exceptions.HttpException;
import net.mnio.springbooter.util.log.Log;
import org.slf4j.Logger;
import org.slf4j.event.Level;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ErrorHandlerComponent {

    @Log
    private Logger log;

    ResponseEntity<Object> handleException(final HttpException t) {
        return handleException(t, t.getStatus(), t.getData());
    }

    /**
     * @param data is sent to the client, must not contain internals like SQL
     */
    ResponseEntity<Object> handleException(final Throwable t, final HttpStatus status, final Map<String, Object> data) {
        final ExceptionDto dto = new ExceptionDto(t.getClass().getSimpleName(), status, data);
        final Level level = status.is5xxServerError() ? Level.ERROR : Level.DEBUG;
        log.atLevel(level).setCause(t).log("{} (exception id: {}, http status: {})", dto.getName(), dto.getId(), dto.getStatus());
        return ResponseEntity.status(status).body(dto);
    }
}
