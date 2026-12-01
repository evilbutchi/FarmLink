package com.farmlink.exception;

/** A request that is well-formed but not allowed in the current state (e.g. not enough stock). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) { super(message); }
}
