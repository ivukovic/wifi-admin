package com.ht.wifiadmin.inf.exception;

/**
 * The upstream SOAP platform could not be reached or returned an unexpected fault
 * (maps to HTTP 502 Bad Gateway).
 */
public class PlatformException extends RuntimeException {

    public PlatformException(String message) {
        super(message);
    }

    public PlatformException(String message, Throwable cause) {
        super(message, cause);
    }
}
