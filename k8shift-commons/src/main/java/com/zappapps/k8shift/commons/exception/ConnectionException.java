package com.zappapps.k8shift.commons.exception;

/**
 * Raised when a cluster connection cannot be established or verified.
 */
public class ConnectionException extends K8ShiftException {

    public ConnectionException(String message) {
        super(message);
    }

    public ConnectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
