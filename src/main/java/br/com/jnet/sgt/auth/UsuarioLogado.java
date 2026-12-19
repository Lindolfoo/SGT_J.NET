package br.com.jnet.sgt.auth;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Usuário logado nas telas (sessão), equivalente ao token JWT da API. */
public record UsuarioLogado(Long id, String nome, String email, String senhaHash, Perfil perfil, boolean ativo)
        implements UserDetails {

    public static UsuarioLogado de(Usuario u) {
        return new UsuarioLogado(u.getId(), u.getNome(), u.getEmail(), u.getSenhaHash(), u.getPerfil(), u.isAtivo());
    }

    public UsuarioAutenticado autenticado() {
        return new UsuarioAutenticado(id, perfil);
    }

    public String primeiroNome() {
        return nome.split(" ")[0];
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}
