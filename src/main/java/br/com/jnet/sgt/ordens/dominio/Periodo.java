package br.com.jnet.sgt.ordens.dominio;

public enum Periodo {
    MANHA("Manhã"),
    TARDE("Tarde");

    private final String rotulo;

    Periodo(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. */
    public String getRotulo() {
        return rotulo;
    }
}
