package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Mudança de status feita em campo. Ao concluir, o técnico informa o que instalou,
 * retirou e gastou; isso dá baixa automática no estoque.
 */
public record AlterarStatusRequest(
        @NotNull StatusOrdem status,
        @Size(max = 500) String observacao,
        List<@Size(min = 1, max = 60) String> equipamentosInstalados,
        List<@Valid EquipamentoRetirado> equipamentosRetirados,
        List<@Valid MaterialUsado> materiaisUsados) {

    public AlterarStatusRequest {
        equipamentosInstalados = equipamentosInstalados == null ? List.of() : List.copyOf(equipamentosInstalados);
        equipamentosRetirados = equipamentosRetirados == null ? List.of() : List.copyOf(equipamentosRetirados);
        materiaisUsados = materiaisUsados == null ? List.of() : List.copyOf(materiaisUsados);
    }

    public AlterarStatusRequest(StatusOrdem status, String observacao) {
        this(status, observacao, List.of(), List.of(), List.of());
    }

    public boolean informouItens() {
        return !equipamentosInstalados.isEmpty() || !equipamentosRetirados.isEmpty() || !materiaisUsados.isEmpty();
    }
}
