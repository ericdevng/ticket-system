package com.ticketsystem.domain.exception;

/**
 * Regla de negocio incumplida. El código corresponde al status HTTP que usaba
 * el backend Laravel (403 o 422).
 */
public class BusinessException extends RuntimeException {

    private final int status;

    public BusinessException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
