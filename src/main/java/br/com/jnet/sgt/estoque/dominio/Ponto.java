package br.com.jnet.sgt.estoque.dominio;

import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dominio.Tecnico;

/** Um lugar onde um item pode estar: almoxarifado, com um técnico ou em um cliente. */
public record Ponto(Local local, Tecnico tecnico, Cliente cliente) {

    public static final Ponto FORNECEDOR = new Ponto(Local.FORNECEDOR, null, null);
    public static final Ponto ALMOXARIFADO = new Ponto(Local.ALMOXARIFADO, null, null);

    public static Ponto tecnico(Tecnico t) {
        return new Ponto(Local.TECNICO, t, null);
    }

    public static Ponto cliente(Cliente c) {
        return new Ponto(Local.CLIENTE, null, c);
    }

    public String descricao() {
        return switch (local) {
            case FORNECEDOR -> "fornecedor";
            case ALMOXARIFADO -> "almoxarifado";
            case TECNICO -> "técnico " + tecnico.getNome();
            case CLIENTE -> "cliente " + cliente.getNome();
        };
    }
}
