package com.zappapps.k8shift.commons.model;

/**
 * Connection state between the desktop app and the cluster API.
 */
public enum ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}
