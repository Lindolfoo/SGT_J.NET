package br.com.jnet.sgt.ordens.dominio;

import br.com.jnet.sgt.ordens.dto.EquipamentoRetirado;
import br.com.jnet.sgt.ordens.dto.MaterialUsado;

import java.util.List;

/**
 * Publicado quando uma ordem é concluída. Os ouvintes (como o estoque) rodam de forma
 * síncrona, na mesma transação: se recusarem a baixa, a conclusão também é desfeita.
 */
public record OrdemConcluidaEvent(
        OrdemServico ordem,
        Long usuarioId,
        List<String> equipamentosInstalados,
        List<EquipamentoRetirado> equipamentosRetirados,
        List<MaterialUsado> materiaisUsados) {
}
