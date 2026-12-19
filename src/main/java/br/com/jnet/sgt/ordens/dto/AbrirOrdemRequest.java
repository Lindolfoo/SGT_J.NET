package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AbrirOrdemRequest(
        @NotNull Long clienteId,
        @NotNull TipoOrdem tipo,
        @Size(max = 1000) String descricao) {
}
