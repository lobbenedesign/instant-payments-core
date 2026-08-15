package it.bancasandbox.instantpayments.iso20022;

public class Iso20022ParseException extends RuntimeException {
    public Iso20022ParseException(String message, Throwable cause) {
        super(message, cause);
    }

    public Iso20022ParseException(String message) {
        super(message);
    }
}
