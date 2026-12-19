package br.com.jnet.sgt.estoque.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.estoque.dominio.*;
import br.com.jnet.sgt.estoque.dto.*;
import br.com.jnet.sgt.estoque.repositorio.*;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ConsultaEstoqueService {

    private final TipoItemRepository tipos;
    private final EquipamentoRepository equipamentos;
    private final SaldoMaterialRepository saldos;
    private final MovimentacaoRepository movimentacoes;
    private final TecnicoRepository tecnicos;

    public ConsultaEstoqueService(TipoItemRepository tipos, EquipamentoRepository equipamentos,
                                  SaldoMaterialRepository saldos, MovimentacaoRepository movimentacoes,
                                  TecnicoRepository tecnicos) {
        this.tipos = tipos;
        this.equipamentos = equipamentos;
        this.saldos = saldos;
        this.movimentacoes = movimentacoes;
        this.tecnicos = tecnicos;
    }

    /** Saldo de cada item ativo no almoxarifado e com os técnicos. */
    public List<SaldoItemResponse> saldos() {
        Map<Long, BigDecimal> almox = new HashMap<>();
        Map<Long, BigDecimal> comTecnicos = new HashMap<>();
        for (ContagemEquipamentos c : equipamentos.contarPorTipoELocal(EstadoEquipamento.FUNCIONANDO)) {
            Map<Long, BigDecimal> alvo = switch (c.local()) {
                case ALMOXARIFADO -> almox;
                case TECNICO -> comTecnicos;
                default -> null;
            };
            if (alvo != null) alvo.merge(c.tipoItemId(), BigDecimal.valueOf(c.quantidade()), BigDecimal::add);
        }
        for (SaldoMaterial s : saldos.findAll()) {
            (s.getTecnico() == null ? almox : comTecnicos).merge(s.getTipoItem().getId(), s.getQuantidade(), BigDecimal::add);
        }
        return tipos.findAllByOrderByNomeAsc().stream()
                .filter(TipoItem::isAtivo)
                .map(t -> {
                    BigDecimal noAlmox = almox.getOrDefault(t.getId(), BigDecimal.ZERO);
                    boolean abaixo = t.getEstoqueMinimo().signum() > 0 && noAlmox.compareTo(t.getEstoqueMinimo()) < 0;
                    return new SaldoItemResponse(t.getId(), t.getNome(), t.getCategoria(), t.getUnidade(), noAlmox,
                            comTecnicos.getOrDefault(t.getId(), BigDecimal.ZERO), t.getEstoqueMinimo(), abaixo);
                })
                .toList();
    }

    public List<SaldoItemResponse> alertasDeEstoqueMinimo() {
        return saldos().stream().filter(SaldoItemResponse::abaixoDoMinimo).toList();
    }

    public EstoqueTecnicoResponse doTecnico(Long tecnicoId) {
        Tecnico t = tecnicos.findById(tecnicoId).orElseThrow(() -> new RecursoNaoEncontradoException("Técnico", tecnicoId));
        List<EquipamentoResponse> equips = equipamentos.findByTecnicoIdOrderByNumeroSerie(tecnicoId).stream()
                .map(EquipamentoResponse::de).toList();
        List<MaterialComTecnico> materiais = saldos.findByTecnicoId(tecnicoId).stream()
                .filter(s -> s.getQuantidade().signum() > 0)
                .map(s -> new MaterialComTecnico(s.getTipoItem().getId(), s.getTipoItem().getNome(),
                        s.getTipoItem().getUnidade(), s.getQuantidade()))
                .sorted(Comparator.comparing(MaterialComTecnico::nome))
                .toList();
        return new EstoqueTecnicoResponse(t.getId(), t.getNome(), equips, materiais);
    }

    public EstoqueTecnicoResponse doUsuario(UsuarioAutenticado quem) {
        Tecnico t = tecnicos.findByUsuarioId(quem.id())
                .orElseThrow(() -> new RegraNegocioException("O usuário logado não está cadastrado como técnico"));
        return doTecnico(t.getId());
    }

    public Page<EquipamentoResponse> equipamentos(FiltroEquipamentos filtro, Pageable pageable) {
        return equipamentos.findAll(EquipamentoSpecs.filtrar(filtro), pageable).map(EquipamentoResponse::de);
    }

    /** Rastreio completo de um equipamento, da compra até onde está hoje. */
    public List<MovimentacaoResponse> rastreio(String numeroSerie) {
        String serie = numeroSerie.strip().toUpperCase();
        if (equipamentos.findByNumeroSerie(serie).isEmpty()) {
            throw new RecursoNaoEncontradoException("Equipamento com número de série", serie);
        }
        return movimentacoes.findByEquipamentoNumeroSerieOrderByCriadoEmAscIdAsc(serie).stream()
                .map(MovimentacaoResponse::de).toList();
    }

    public Page<MovimentacaoResponse> movimentacoes(FiltroMovimentacoes filtro, Pageable pageable) {
        return movimentacoes.findAll(MovimentacaoSpecs.filtrar(filtro), pageable).map(MovimentacaoResponse::de);
    }
}
