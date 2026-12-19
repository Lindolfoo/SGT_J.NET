package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.Tecnico;

public record TecnicoResponse(Long id, String nome, String telefone, String email, boolean ativo) {
    public static TecnicoResponse de(Tecnico t) {
        return new TecnicoResponse(t.getId(), t.getNome(), t.getTelefone(), t.getUsuario().getEmail(), t.isAtivo());
    }
}
