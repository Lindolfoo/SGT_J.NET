package br.com.jnet.sgt.estoque.dominio;

public enum Local {
    FORNECEDOR("Fornecedor"),
    ALMOXARIFADO("Almoxarifado"),
    TECNICO("Com técnico"),
    CLIENTE("No cliente");

    private final String rotulo;

    Local(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
