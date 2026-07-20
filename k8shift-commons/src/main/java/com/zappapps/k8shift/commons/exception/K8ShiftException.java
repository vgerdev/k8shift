package com.zappapps.k8shift.commons.exception;

/**
 * Base checked exception for k8shift domain errors.
 */
public class K8ShiftException extends Exception {

    public K8ShiftException(String message) {
        super(message);
    }

    public K8ShiftException(String message, Throwable cause) {
        super(message, cause);
    }
}
