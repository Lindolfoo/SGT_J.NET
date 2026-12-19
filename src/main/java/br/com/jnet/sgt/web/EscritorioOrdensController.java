package br.com.jnet.sgt.web;

import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.checklist.servico.ChecklistService;
import br.com.jnet.sgt.checklist.servico.FotoService;
import br.com.jnet.sgt.estoque.dto.FiltroMovimentacoes;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.ordens.dominio.Periodo;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.servico.ClienteService;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.EnumSet;

@Controller
@RequestMapping("/escritorio/ordens")
class EscritorioOrdensController {

    private final OrdemServicoService ordens;
    private final ClienteService clientes;
    private final TecnicoService tecnicos;
    private final ChecklistService checklists;
    private final FotoService fotos;
    private final ConsultaEstoqueService estoque;

    EscritorioOrdensController(OrdemServicoService ordens, ClienteService clientes, TecnicoService tecnicos,
                               ChecklistService checklists, FotoService fotos, ConsultaEstoqueService estoque) {
        this.ordens = ordens;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.checklists = checklists;
        this.fotos = fotos;
        this.estoque = estoque;
    }

    /** Lista com filtros. Com HTMX, só a tabela é devolvida ao mudar um filtro. */
    @GetMapping
    String listar(@ModelAttribute("filtro") FiltroOrdens filtro,
                  @PageableDefault(size = 20, sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable,
                  @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        model.addAttribute("pagina", ordens.listar(filtro, pageable));
        model.addAttribute("tecnicos", tecnicos.listar());
        model.addAttribute("statusTodos", StatusOrdem.values());
        model.addAttribute("tipos", TipoOrdem.values());
        return htmx != null ? "escritorio/ordens :: tabela" : "escritorio/ordens";
    }

    @GetMapping("/nova")
    String nova(@RequestParam(required = false) Long clienteId, Model model) {
        model.addAttribute("clientes", clientes.listar(null, PageRequest.of(0, 1000, Sort.by("nome"))).getContent());
        model.addAttribute("tipos", TipoOrdem.values());
        model.addAttribute("clienteId", clienteId);
        return "escritorio/ordem-nova";
    }

    @PostMapping
    String abrir(@Valid @ModelAttribute AbrirOrdemRequest r, @AuthenticationPrincipal UsuarioLogado eu,
                 RedirectAttributes flash) {
        OrdemServicoResponse o = ordens.abrir(r, eu.autenticado());
        flash.addFlashAttribute("sucesso", "Ordem #" + o.id() + " aberta. Agora escolha o técnico e a data.");
        return "redirect:/escritorio/ordens/" + o.id();
    }

    @GetMapping("/{id}")
    String detalhe(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu, Model model) {
        var quem = eu.autenticado();
        OrdemServicoResponse o = ordens.buscar(id, quem);
        model.addAttribute("o", o);
        model.addAttribute("historico", ordens.historico(id, quem));
        model.addAttribute("tecnicos", tecnicos.listar().stream().filter(t -> t.ativo()).toList());
        model.addAttribute("periodos", Periodo.values());
        if (EnumSet.of(StatusOrdem.EM_ANDAMENTO, StatusOrdem.CONCLUIDA).contains(o.status())) {
            model.addAttribute("checklist", checklists.visualizar(id, quem));
            model.addAttribute("fotos", fotos.listar(id, quem));
            model.addAttribute("movimentacoes", estoque.movimentacoes(
                    new FiltroMovimentacoes(null, null, null, id, null, null), PageRequest.of(0, 50)).getContent());
        }
        return "escritorio/ordem";
    }

    @PostMapping("/{id}/atribuir")
    String atribuir(@PathVariable Long id, @Valid @ModelAttribute AtribuirOrdemRequest r,
                    @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        OrdemServicoResponse o = ordens.atribuir(id, r, eu.autenticado());
        flash.addFlashAttribute("sucesso", "Ordem agendada para " + o.tecnicoNome() + ".");
        return "redirect:/escritorio/ordens/" + id;
    }

    @PostMapping("/{id}/cancelar")
    String cancelar(@PathVariable Long id, @Valid @ModelAttribute CancelarOrdemRequest r,
                    @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        ordens.cancelar(id, r, eu.autenticado());
        flash.addFlashAttribute("sucesso", "Ordem #" + id + " cancelada.");
        return "redirect:/escritorio/ordens/" + id;
    }

    @PostMapping("/{id}/reabrir")
    String reabrir(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        OrdemServicoResponse nova = ordens.reabrir(id, null, eu.autenticado());
        flash.addFlashAttribute("sucesso", "Criada a ordem #" + nova.id() + ", ligada à #" + id + ".");
        return "redirect:/escritorio/ordens/" + nova.id();
    }
}
