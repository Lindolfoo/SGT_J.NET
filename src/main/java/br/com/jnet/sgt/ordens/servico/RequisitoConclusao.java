package br.com.jnet.sgt.ordens.servico;

import br.com.jnet.sgt.ordens.dominio.OrdemServico;

/**
 * Condição que outro módulo exige para uma ordem ser concluída (por exemplo, checklist
 * completo). O módulo de ordens só conhece esta interface, não quem a implementa.
 */
public interface RequisitoConclusao {

    /** Lança RegraNegocioException se a ordem ainda não pode ser concluída. */
    void verificar(OrdemServico ordem);
}
