package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.EstadoEquipamento;
import br.com.jnet.sgt.estoque.dominio.Local;

public record FiltroEquipamentos(
        String numeroSerie, Long tipoItemId, Local local, EstadoEquipamento estado, Long tecnicoId, Long clienteId) {
}
