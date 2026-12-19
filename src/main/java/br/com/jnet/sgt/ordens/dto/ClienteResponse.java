package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.Cliente;

public record ClienteResponse(Long id, String nome, String endereco, String telefone, String plano) {
    public static ClienteResponse de(Cliente c) {
        return new ClienteResponse(c.getId(), c.getNome(), c.getEndereco(), c.getTelefone(), c.getPlano());
    }
}
