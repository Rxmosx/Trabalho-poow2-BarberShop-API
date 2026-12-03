package org.rest.apirest_barbershop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.LocalTime;

/** Grade de atendimento: antes eram os numeros 8, 17:30 e 30 espalhados no service. */
@ConfigurationProperties(prefix = "barbearia.agenda")
public record AgendaProperties(
        @DefaultValue("08:00") LocalTime abertura,
        @DefaultValue("17:30") LocalTime ultimoHorario,
        @DefaultValue("30") int intervaloMinutos
) {

    /** Hora em que a barbearia fecha: o ultimo atendimento ocupa um intervalo completo. */
    public LocalTime fechamento() {
        return ultimoHorario.plusMinutes(intervaloMinutos);
    }
}
