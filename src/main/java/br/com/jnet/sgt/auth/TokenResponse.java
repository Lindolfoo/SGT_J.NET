package br.com.jnet.sgt.auth;

import java.time.Instant;

public record TokenResponse(String token, Instant expiraEm, String nome, Perfil perfil) {
}
