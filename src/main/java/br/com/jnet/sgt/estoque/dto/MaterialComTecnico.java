package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.Unidade;

import java.math.BigDecimal;

public record MaterialComTecnico(Long tipoItemId, String nome, Unidade unidade, BigDecimal quantidade) {
}
