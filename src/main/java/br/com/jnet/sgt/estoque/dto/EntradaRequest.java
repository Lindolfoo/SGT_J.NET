package br.com.jnet.sgt.estoque.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Entrada de compra no almoxarifado. Equipamentos: informe os números de série.
 * Materiais: informe a quantidade.
 */
public record EntradaRequest(
        @NotNull Long tipoItemId,
        List<@NotBlank @Size(max = 60) String> numerosSerie,
        @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal quantidade,
        @Size(max = 500) String observacao) {

    public EntradaRequest {
        numerosSerie = numerosSerie == null ? List.of() : List.copyOf(numerosSerie);
    }
}
