package com.college.api;

/** Raised when a roll number is already used by another student. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
