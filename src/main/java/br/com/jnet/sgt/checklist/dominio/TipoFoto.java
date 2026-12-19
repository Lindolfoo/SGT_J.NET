package br.com.jnet.sgt.checklist.dominio;

public enum TipoFoto {
    CTO("CTO"),
    PONTO_TERMINACAO("Ponto de terminação"),
    EQUIPAMENTO("Equipamento instalado"),
    /** Assinatura do cliente desenhada na tela; não conta como foto do serviço. */
    ASSINATURA("Assinatura"),
    OUTRA("Outra");

    private final String rotulo;

    TipoFoto(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
