package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.CategoriaItem;
import br.com.jnet.sgt.estoque.dominio.TipoItem;
import br.com.jnet.sgt.estoque.dominio.Unidade;

import java.math.BigDecimal;

public record TipoItemResponse(Long id, String nome, CategoriaItem categoria, Unidade unidade,
                               BigDecimal estoqueMinimo, boolean ativo) {
    public static TipoItemResponse de(TipoItem t) {
        return new TipoItemResponse(t.getId(), t.getNome(), t.getCategoria(), t.getUnidade(), t.getEstoqueMinimo(), t.isAtivo());
    }
}
