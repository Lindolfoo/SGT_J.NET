package br.com.jnet.sgt.web;

import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.estoque.dominio.CategoriaItem;
import br.com.jnet.sgt.estoque.dominio.EstadoEquipamento;
import br.com.jnet.sgt.estoque.dominio.Unidade;
import br.com.jnet.sgt.estoque.dto.*;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.estoque.servico.MovimentacaoService;
import br.com.jnet.sgt.estoque.servico.TipoItemService;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/escritorio/estoque")
class EscritorioEstoqueController {

    private final ConsultaEstoqueService consultas;
    private final MovimentacaoService movimentacoes;
    private final TipoItemService tipos;
    private final TecnicoService tecnicos;

    EscritorioEstoqueController(ConsultaEstoqueService consultas, MovimentacaoService movimentacoes,
                                TipoItemService tipos, TecnicoService tecnicos) {
        this.consultas = consultas;
        this.movimentacoes = movimentacoes;
        this.tipos = tipos;
        this.tecnicos = tecnicos;
    }

    @GetMapping
    String estoque(@RequestParam(required = false) String serie, Model model) {
        model.addAttribute("saldos", consultas.saldos());
        model.addAttribute("tipos", tipos.listar().stream().filter(TipoItemResponse::ativo).toList());
        model.addAttribute("tecnicos", tecnicos.listar().stream().filter(t -> t.ativo()).toList());
        model.addAttribute("categorias", CategoriaItem.values());
        model.addAttribute("unidades", Unidade.values());
        model.addAttribute("recentes", consultas.movimentacoes(
                new FiltroMovimentacoes(null, null, null, null, null, null),
                PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "criadoEm"))).getContent());
        if (serie != null && !serie.isBlank()) {
            model.addAttribute("serie", serie);
            model.addAttribute("encontrados", consultas.equipamentos(
                    new FiltroEquipamentos(serie, null, null, null, null, null), PageRequest.of(0, 20)).getContent());
        }
        return "escritorio/estoque";
    }

    @PostMapping("/tipos")
    String novoTipo(@Valid @ModelAttribute TipoItemRequest r, RedirectAttributes flash) {
        tipos.criar(r);
        flash.addFlashAttribute("sucesso", "Item " + r.nome() + " cadastrado.");
        return "redirect:/escritorio/estoque";
    }

    /** Equipamentos: um número de série por linha. Materiais: quantidade. */
    @PostMapping("/entrada")
    String entrada(@RequestParam Long tipoItemId, @RequestParam(required = false) String numerosSerie,
                   @RequestParam(required = false) BigDecimal quantidade,
                   @RequestParam(required = false) String observacao,
                   @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        List<String> series = separar(numerosSerie);
        var feitas = movimentacoes.entrada(new EntradaRequest(tipoItemId, series,
                series.isEmpty() ? quantidade : null, observacao), eu.autenticado());
        flash.addFlashAttribute("sucesso", "Entrada registrada (" + feitas.size() + " lançamento(s)).");
        return "redirect:/escritorio/estoque";
    }

    @PostMapping("/saida")
    String saida(@RequestParam Long tecnicoId, @RequestParam(required = false) String numerosSerie,
                 @RequestParam(required = false) Long materialId, @RequestParam(required = false) BigDecimal quantidade,
                 @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        movimentacoes.saidaParaTecnico(transferencia(tecnicoId, numerosSerie, materialId, quantidade), eu.autenticado());
        flash.addFlashAttribute("sucesso", "Itens entregues ao técnico.");
        return "redirect:/escritorio/estoque";
    }

    @PostMapping("/devolucao")
    String devolucao(@RequestParam Long tecnicoId, @RequestParam(required = false) String numerosSerie,
                     @RequestParam(required = false) Long materialId, @RequestParam(required = false) BigDecimal quantidade,
                     @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        movimentacoes.devolucaoDoTecnico(transferencia(tecnicoId, numerosSerie, materialId, quantidade), eu.autenticado());
        flash.addFlashAttribute("sucesso", "Devolução registrada.");
        return "redirect:/escritorio/estoque/tecnicos/" + tecnicoId;
    }

    @GetMapping("/equipamentos/{serie}")
    String equipamento(@PathVariable String serie, Model model) {
        var encontrados = consultas.equipamentos(new FiltroEquipamentos(serie, null, null, null, null, null),
                PageRequest.of(0, 20)).getContent().stream()
                .filter(e -> e.numeroSerie().equalsIgnoreCase(serie.strip())).toList();
        if (encontrados.isEmpty()) {
            throw new br.com.jnet.sgt.comum.RecursoNaoEncontradoException("Equipamento", serie);
        }
        model.addAttribute("e", encontrados.getFirst());
        model.addAttribute("rastreio", consultas.rastreio(serie));
        model.addAttribute("estados", EstadoEquipamento.values());
        return "escritorio/equipamento";
    }

    @PostMapping("/equipamentos/{serie}/retirada")
    String retirada(@PathVariable String serie, @RequestParam EstadoEquipamento estado,
                    @RequestParam(required = false) String observacao,
                    @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        movimentacoes.retirada(new RetiradaRequest(serie, estado, observacao), eu.autenticado());
        flash.addFlashAttribute("sucesso", "Equipamento voltou para o almoxarifado.");
        return "redirect:/escritorio/estoque/equipamentos/" + serie;
    }

    @GetMapping("/tecnicos/{id}")
    String doTecnico(@PathVariable Long id, Model model) {
        model.addAttribute("estoque", consultas.doTecnico(id));
        return "escritorio/estoque-tecnico";
    }

    private static TransferenciaTecnicoRequest transferencia(Long tecnicoId, String numerosSerie, Long materialId,
                                                             BigDecimal quantidade) {
        List<ItemQuantidade> materiais = materialId != null && quantidade != null
                ? List.of(new ItemQuantidade(materialId, quantidade)) : List.of();
        return new TransferenciaTecnicoRequest(tecnicoId, separar(numerosSerie), materiais, null);
    }

    /** Aceita números de série separados por linha, vírgula, ponto e vírgula ou espaço. */
    static List<String> separar(String texto) {
        if (texto == null) return List.of();
        return Arrays.stream(texto.split("[\\s,;]+")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }
}
