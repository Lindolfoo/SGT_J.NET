package br.com.jnet.sgt.ordens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 255) String endereco,
        @NotBlank @Size(max = 30) String telefone,
        @NotBlank @Size(max = 60) String plano) {
}
