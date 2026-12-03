package org.rest.apirest_barbershop.model;

/**
 * Ciclo de vida de um agendamento. O rotulo e o texto devolvido pela API
 * (mantem o formato historico "Confirmado", "Concluido", "Cancelado").
 */
public enum StatusAgendamento {
    CONFIRMADO("Confirmado"),
    CONCLUIDO("Concluido"),
    CANCELADO("Cancelado");

    private final String rotulo;

    StatusAgendamento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Statuses que ocupam a agenda do profissional. */
    public boolean ocupaHorario() {
        return this != CANCELADO;
    }
}
