package br.com.jnet.sgt.estoque.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Saída do almoxarifado para o técnico, ou devolução do técnico ao almoxarifado. */
public record TransferenciaTecnicoRequest(
        @NotNull Long tecnicoId,
        List<@NotBlank @Size(max = 60) String> numerosSerie,
        List<@Valid ItemQuantidade> materiais,
        @Size(max = 500) String observacao) {

    public TransferenciaTecnicoRequest {
        numerosSerie = numerosSerie == null ? List.of() : List.copyOf(numerosSerie);
        materiais = materiais == null ? List.of() : List.copyOf(materiais);
    }
}
