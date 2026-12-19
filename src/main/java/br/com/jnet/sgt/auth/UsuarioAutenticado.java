package br.com.jnet.sgt.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/** Quem está fazendo a requisição, extraído do token JWT. */
public record UsuarioAutenticado(Long id, Perfil perfil) {

    public static UsuarioAutenticado de(Jwt jwt) {
        return new UsuarioAutenticado(Long.valueOf(jwt.getSubject()), Perfil.valueOf(jwt.getClaimAsString("perfil")));
    }

    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }
}
