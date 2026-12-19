package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.Equipamento;
import br.com.jnet.sgt.estoque.dominio.EstadoEquipamento;
import br.com.jnet.sgt.estoque.dominio.Local;

public record EquipamentoResponse(
        Long id, String numeroSerie, Long tipoItemId, String tipoItem, Local local, EstadoEquipamento estado,
        Long tecnicoId, String tecnicoNome, Long clienteId, String clienteNome) {

    public static EquipamentoResponse de(Equipamento e) {
        return new EquipamentoResponse(e.getId(), e.getNumeroSerie(), e.getTipoItem().getId(), e.getTipoItem().getNome(),
                e.getLocal(), e.getEstado(),
                e.getTecnico() == null ? null : e.getTecnico().getId(),
                e.getTecnico() == null ? null : e.getTecnico().getNome(),
                e.getCliente() == null ? null : e.getCliente().getId(),
                e.getCliente() == null ? null : e.getCliente().getNome());
    }
}
