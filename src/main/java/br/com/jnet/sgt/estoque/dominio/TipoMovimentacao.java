package br.com.jnet.sgt.estoque.dominio;

public enum TipoMovimentacao {
    /** Fornecedor → almoxarifado. */
    ENTRADA_COMPRA,
    /** Almoxarifado → técnico. */
    SAIDA_TECNICO,
    /** Técnico → almoxarifado. */
    DEVOLUCAO_TECNICO,
    /** Técnico → cliente, na conclusão da ordem de serviço. */
    INSTALACAO,
    /** Material gasto no cliente, na conclusão da ordem de serviço. */
    CONSUMO,
    /** Cliente → almoxarifado. */
    RETIRADA
}
