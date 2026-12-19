package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.CategoriaItem;
import br.com.jnet.sgt.estoque.dominio.Unidade;

import java.math.BigDecimal;

/**
 * Posição de um item. Para equipamentos conta apenas os que funcionam.
 * {@code abaixoDoMinimo} compara o almoxarifado com o estoque mínimo.
 */
public record SaldoItemResponse(
        Long tipoItemId, String nome, CategoriaItem categoria, Unidade unidade,
        BigDecimal almoxarifado, BigDecimal comTecnicos, BigDecimal estoqueMinimo, boolean abaixoDoMinimo) {
}
