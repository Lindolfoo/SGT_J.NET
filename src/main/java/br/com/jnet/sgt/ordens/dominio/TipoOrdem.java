package br.com.jnet.sgt.ordens.dominio;

public enum TipoOrdem {
    INSTALACAO("Instalação"),
    MANUTENCAO("Manutenção"),
    TROCA_EQUIPAMENTO("Troca de equipamento"),
    MUDANCA_ENDERECO("Mudança de endereço"),
    RETIRADA("Retirada");

    private final String rotulo;

    TipoOrdem(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
