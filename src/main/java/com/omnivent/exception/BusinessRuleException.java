package com.omnivent.exception;

/** A rule was broken. The message is written for the end user and is shown as an error alert. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) { super(message); }
}
