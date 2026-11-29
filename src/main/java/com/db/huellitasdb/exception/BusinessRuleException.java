package com.db.huellitasdb.exception;

/** Indica que la petición existe pero incumple una regla de negocio; se responde 409. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
