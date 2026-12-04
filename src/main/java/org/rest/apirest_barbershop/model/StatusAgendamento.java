package org.rest.apirest_barbershop.model;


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
}
