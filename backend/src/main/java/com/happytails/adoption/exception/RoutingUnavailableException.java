package com.happytails.adoption.exception;

public class RoutingUnavailableException extends RuntimeException {

    public RoutingUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}