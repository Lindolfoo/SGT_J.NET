package br.com.jnet.sgt.ordens.servico;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import br.com.jnet.sgt.ordens.dto.AtualizarTecnicoRequest;
import br.com.jnet.sgt.ordens.dto.NovoTecnicoRequest;
import br.com.jnet.sgt.ordens.dto.TecnicoResponse;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TecnicoService {

    private final TecnicoRepository tecnicos;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public TecnicoService(TecnicoRepository tecnicos, UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.tecnicos = tecnicos;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Cadastra o técnico junto com o login que ele usará no celular. */
    public TecnicoResponse criar(NovoTecnicoRequest r) {
        if (usuarios.existsByEmailIgnoreCase(r.email())) {
            throw new RegraNegocioException("Já existe um usuário com o e-mail " + r.email());
        }
        Usuario usuario = usuarios.save(new Usuario(r.nome(), r.email(), passwordEncoder.encode(r.senha()), Perfil.TECNICO));
        return TecnicoResponse.de(tecnicos.save(new Tecnico(r.nome(), r.telefone(), usuario)));
    }

    public TecnicoResponse atualizar(Long id, AtualizarTecnicoRequest r) {
        Tecnico t = obter(id);
        t.atualizar(r.nome(), r.telefone(), r.ativo());
        return TecnicoResponse.de(t);
    }

    @Transactional(readOnly = true)
    public List<TecnicoResponse> listar() {
        return tecnicos.findAllByOrderByNomeAsc().stream().map(TecnicoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public TecnicoResponse buscar(Long id) {
        return TecnicoResponse.de(obter(id));
    }

    Tecnico obter(Long id) {
        return tecnicos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Técnico", id));
    }
}
