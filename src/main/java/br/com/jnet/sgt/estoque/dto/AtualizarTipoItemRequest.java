package br.com.jnet.sgt.estoque.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record AtualizarTipoItemRequest(
        @NotBlank @Size(max = 80) String nome,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal estoqueMinimo,
        boolean ativo) {
}
