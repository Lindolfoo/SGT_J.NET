package br.com.jnet.sgt.estoque.dominio;

public enum TipoMovimentacao {
    /** Fornecedor → almoxarifado. */
    ENTRADA_COMPRA("Compra"),
    /** Almoxarifado → técnico. */
    SAIDA_TECNICO("Saída para técnico"),
    /** Técnico → almoxarifado. */
    DEVOLUCAO_TECNICO("Devolução do técnico"),
    /** Técnico → cliente, na conclusão da ordem de serviço. */
    INSTALACAO("Instalação"),
    /** Material gasto no cliente, na conclusão da ordem de serviço. */
    CONSUMO("Consumo"),
    /** Cliente → almoxarifado. */
    RETIRADA("Retirada");

    private final String rotulo;

    TipoMovimentacao(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
