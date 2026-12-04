package org.rest.apirest_barbershop.repository;

import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Configuracao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracaoRepository extends JpaRepository<Configuracao, Integer> {

    /** A barbearia tem um unico registro de configuracao. */
    default Configuracao carregar() {
        return findById(Configuracao.ID_UNICO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Configuração da barbearia não encontrada."));
    }
}
