
package com.jobtrack.exception;

public class LoginTemporarilyLockedException extends RuntimeException {

    public LoginTemporarilyLockedException(String message) {
        super(message);
    }
}

