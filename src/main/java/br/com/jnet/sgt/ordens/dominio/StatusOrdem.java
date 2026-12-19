package br.com.jnet.sgt.ordens.dominio;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de uma ordem de serviço.
 *
 * <pre>
 * ABERTA ──► AGENDADA ──► EM_ANDAMENTO ──► CONCLUIDA
 *    │           │              │
 *    └───────────┴──────────────┴──► CANCELADA
 * </pre>
 *
 * CONCLUIDA e CANCELADA são finais: reabrir gera uma nova ordem ligada à anterior.
 */
public enum StatusOrdem {
    ABERTA("Aberta"),
    AGENDADA("Agendada"),
    EM_ANDAMENTO("Em andamento"),
    CONCLUIDA("Concluída"),
    CANCELADA("Cancelada");

    private final String rotulo;

    StatusOrdem(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }

    public Set<StatusOrdem> proximosPermitidos() {
        return switch (this) {
            case ABERTA -> EnumSet.of(AGENDADA, CANCELADA);
            case AGENDADA -> EnumSet.of(AGENDADA, EM_ANDAMENTO, CANCELADA);
            case EM_ANDAMENTO -> EnumSet.of(CONCLUIDA, CANCELADA);
            case CONCLUIDA, CANCELADA -> EnumSet.noneOf(StatusOrdem.class);
        };
    }

    public boolean podeIrPara(StatusOrdem novo) {
        return proximosPermitidos().contains(novo);
    }

    public boolean isFinal() {
        return this == CONCLUIDA || this == CANCELADA;
    }
}
