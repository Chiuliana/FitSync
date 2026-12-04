package com.fitsync.notification.domain;

/** A sender could not deliver a message, e.g. the mail server did not answer (FR-24). */
public class DeliveryFailedException extends RuntimeException {

    public DeliveryFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
