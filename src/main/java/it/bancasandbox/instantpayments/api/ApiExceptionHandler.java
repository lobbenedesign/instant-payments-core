package it.bancasandbox.instantpayments.api;

import it.bancasandbox.instantpayments.domain.DuplicateTransactionException;
import it.bancasandbox.instantpayments.domain.InsufficientFundsException;
import it.bancasandbox.instantpayments.iso20022.Iso20022ParseException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<ErrorBody> onInsufficientFunds(InsufficientFundsException e) {
        return respond(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS", e.getMessage());
    }

    @ExceptionHandler(DuplicateTransactionException.class)
    public ResponseEntity<ErrorBody> onDuplicateTransaction(DuplicateTransactionException e) {
        return respond(HttpStatus.CONFLICT, "DUPLICATE_TRANSACTION", e.getMessage());
    }

    @ExceptionHandler(Iso20022ParseException.class)
    public ResponseEntity<ErrorBody> onIso20022ParseError(Iso20022ParseException e) {
        return respond(HttpStatus.BAD_REQUEST, "ISO20022_PARSE_ERROR", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorBody> onIllegalArgument(IllegalArgumentException e) {
        return respond(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorBody> onIllegalState(IllegalStateException e) {
        return respond(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", e.getMessage());
    }

    private ResponseEntity<ErrorBody> respond(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorBody(code, message, Instant.now()));
    }

    public record ErrorBody(String code, String message, Instant timestamp) {
    }
}
