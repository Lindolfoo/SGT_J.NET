package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.Local;

public record ContagemEquipamentos(Long tipoItemId, Local local, Long quantidade) {
}
