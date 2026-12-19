package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlterarStatusRequest(@NotNull StatusOrdem status, @Size(max = 500) String observacao) {
}
