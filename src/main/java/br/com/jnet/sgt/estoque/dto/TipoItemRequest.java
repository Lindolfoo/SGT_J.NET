package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.CategoriaItem;
import br.com.jnet.sgt.estoque.dominio.Unidade;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TipoItemRequest(
        @NotBlank @Size(max = 80) String nome,
        @NotNull CategoriaItem categoria,
        @NotNull Unidade unidade,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal estoqueMinimo) {
}
