package br.com.jnet.sgt.estoque.dominio;

public enum EstadoEquipamento {
    FUNCIONANDO("Funcionando"),
    DEFEITO("Com defeito");

    private final String rotulo;

    EstadoEquipamento(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
