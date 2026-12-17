package com.newgen.lending.exception;

public class InvalidStateTransitionException extends LendingException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
