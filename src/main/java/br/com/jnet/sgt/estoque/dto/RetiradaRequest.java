package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.EstadoEquipamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Equipamento que volta do cliente para o almoxarifado. */
public record RetiradaRequest(
        @NotBlank @Size(max = 60) String numeroSerie,
        @NotNull EstadoEquipamento estado,
        @Size(max = 500) String observacao) {
}
