package br.com.jnet.sgt.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria o primeiro administrador quando o banco ainda não tem nenhum. */
@Component
@Order(1)
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                        @Value("${app.admin-inicial.nome}") String nome,
                        @Value("${app.admin-inicial.email}") String email,
                        @Value("${app.admin-inicial.senha}") String senha) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.existsByPerfil(Perfil.ADMIN)) {
            return;
        }
        usuarios.save(new Usuario(nome, email, passwordEncoder.encode(senha), Perfil.ADMIN));
        log.warn("Administrador inicial criado: {}. Troque a senha padrão em produção.", email);
    }
}
