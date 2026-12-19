package br.com.jnet.sgt.estoque.servico;

import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.estoque.dominio.TipoItem;
import br.com.jnet.sgt.estoque.dto.AtualizarTipoItemRequest;
import br.com.jnet.sgt.estoque.dto.TipoItemRequest;
import br.com.jnet.sgt.estoque.dto.TipoItemResponse;
import br.com.jnet.sgt.estoque.repositorio.TipoItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TipoItemService {

    private final TipoItemRepository tipos;

    public TipoItemService(TipoItemRepository tipos) {
        this.tipos = tipos;
    }

    public TipoItemResponse criar(TipoItemRequest r) {
        if (tipos.existsByNomeIgnoreCase(r.nome().strip())) {
            throw new RegraNegocioException("Já existe um item chamado " + r.nome());
        }
        return TipoItemResponse.de(tipos.save(new TipoItem(r.nome().strip(), r.categoria(), r.unidade(), r.estoqueMinimo())));
    }

    public TipoItemResponse atualizar(Long id, AtualizarTipoItemRequest r) {
        TipoItem t = obter(id);
        t.atualizar(r.nome().strip(), r.estoqueMinimo(), r.ativo());
        return TipoItemResponse.de(t);
    }

    @Transactional(readOnly = true)
    public List<TipoItemResponse> listar() {
        return tipos.findAllByOrderByNomeAsc().stream().map(TipoItemResponse::de).toList();
    }

    TipoItem obter(Long id) {
        return tipos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Item", id));
    }
}
