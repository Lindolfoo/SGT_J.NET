package br.com.jnet.sgt.ordens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtualizarTecnicoRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 30) String telefone,
        boolean ativo) {
}
