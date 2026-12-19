package br.com.jnet.sgt.ordens.servico;

import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dto.ClienteRequest;
import br.com.jnet.sgt.ordens.dto.ClienteResponse;
import br.com.jnet.sgt.ordens.repositorio.ClienteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    public ClienteResponse criar(ClienteRequest r) {
        return ClienteResponse.de(clientes.save(new Cliente(r.nome(), r.endereco(), r.telefone(), r.plano())));
    }

    public ClienteResponse atualizar(Long id, ClienteRequest r) {
        Cliente c = obter(id);
        c.atualizar(r.nome(), r.endereco(), r.telefone(), r.plano());
        return ClienteResponse.de(c);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(Long id) {
        return ClienteResponse.de(obter(id));
    }

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(String nome, Pageable pageable) {
        Page<Cliente> pagina = (nome == null || nome.isBlank())
                ? clientes.findAll(pageable)
                : clientes.findByNomeContainingIgnoreCase(nome.strip(), pageable);
        return pagina.map(ClienteResponse::de);
    }

    Cliente obter(Long id) {
        return clientes.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }
}
