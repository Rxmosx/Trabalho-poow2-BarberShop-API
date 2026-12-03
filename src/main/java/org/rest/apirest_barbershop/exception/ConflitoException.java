package org.rest.apirest_barbershop.exception;

/** Pedido valido, mas em conflito com o estado atual do recurso (HTTP 409). */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String message) {
        super(message);
    }
}
