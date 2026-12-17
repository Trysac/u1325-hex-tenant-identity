package io.github.trysac.hex_tenant_identity.adapters;

import io.github.trysac.hex_tenant_identity.application.AccessDeniedException;
import io.github.trysac.hex_tenant_identity.domain.IdentityException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps application and domain errors to HTTP responses without leaking tenant data. */
@RestControllerAdvice
public class ApiExceptionHandler {

  /** Creates the handler; Spring discovers it as a {@code @RestControllerAdvice}. */
  public ApiExceptionHandler() {}

  /**
   * Body of an error response.
   *
   * @param code the machine-readable error code
   * @param message the human-readable message
   */
  public record ErrorResponse(String code, String message) {}

  /**
   * Maps access denials, including cross-tenant requests and unknown tenants, to 403.
   *
   * @param error the error
   * @return the 403 response
   */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> forbidden(AccessDeniedException error) {
    return respond(HttpStatus.FORBIDDEN, error);
  }

  /**
   * Maps domain rule violations to 400.
   *
   * @param error the error
   * @return the 400 response
   */
  @ExceptionHandler(IdentityException.class)
  public ResponseEntity<ErrorResponse> badRequest(IdentityException error) {
    return respond(HttpStatus.BAD_REQUEST, error);
  }

  /**
   * Maps malformed input to 400.
   *
   * @param error the error
   * @return the 400 response
   */
  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> invalid(IllegalArgumentException error) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(new ErrorResponse("INVALID_INPUT", "request is not valid"));
  }

  private ResponseEntity<ErrorResponse> respond(HttpStatus status, IdentityException error) {
    return ResponseEntity.status(status)
        .body(new ErrorResponse(error.getCode(), error.getMessage()));
  }
}
