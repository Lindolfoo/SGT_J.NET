package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.checklist.dominio.ModeloChecklist;
import br.com.jnet.sgt.checklist.dto.ModeloChecklistRequest;
import br.com.jnet.sgt.checklist.dto.ModeloChecklistResponse;
import br.com.jnet.sgt.checklist.repositorio.ModeloChecklistRepository;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class ModeloChecklistService {

    private final ModeloChecklistRepository modelos;

    public ModeloChecklistService(ModeloChecklistRepository modelos) {
        this.modelos = modelos;
    }

    @Transactional(readOnly = true)
    public List<ModeloChecklistResponse> listar() {
        return modelos.findAllByOrderByTipoOrdemAsc().stream().map(ModeloChecklistResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ModeloChecklistResponse buscar(TipoOrdem tipo) {
        return ModeloChecklistResponse.de(obter(tipo));
    }

    /** Troca os itens do modelo. Checklists já preenchidos guardam a própria cópia e não mudam. */
    public ModeloChecklistResponse redefinir(TipoOrdem tipo, ModeloChecklistRequest r) {
        Set<String> descricoes = new HashSet<>();
        for (ModeloChecklistRequest.Item i : r.itens()) {
            if (!descricoes.add(i.descricao().strip().toLowerCase())) {
                throw new RegraNegocioException("Item repetido no checklist: " + i.descricao());
            }
        }
        ModeloChecklist modelo = modelos.findByTipoOrdem(tipo).orElseGet(() -> new ModeloChecklist(tipo));
        modelo.redefinir(r.exigeMedicoes(), r.itens().stream()
                .map(i -> new ModeloChecklist.NovoItem(i.descricao(), i.obrigatorio())).toList());
        return ModeloChecklistResponse.de(modelos.saveAndFlush(modelo));
    }

    ModeloChecklist obter(TipoOrdem tipo) {
        return modelos.findByTipoOrdem(tipo).orElseThrow(() -> new RegraNegocioException(
                "Não há modelo de checklist para " + tipo + ". Peça ao administrador para cadastrar."));
    }
}
