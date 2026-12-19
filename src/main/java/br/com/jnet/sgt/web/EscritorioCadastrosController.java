package br.com.jnet.sgt.web;

import br.com.jnet.sgt.estoque.dto.FiltroEquipamentos;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.servico.ClienteService;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Cadastros do escritório: clientes e técnicos. */
@Controller
@RequestMapping("/escritorio")
class EscritorioCadastrosController {

    private final ClienteService clientes;
    private final TecnicoService tecnicos;
    private final OrdemServicoService ordens;
    private final ConsultaEstoqueService estoque;

    EscritorioCadastrosController(ClienteService clientes, TecnicoService tecnicos, OrdemServicoService ordens,
                                  ConsultaEstoqueService estoque) {
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.ordens = ordens;
        this.estoque = estoque;
    }

    @GetMapping("/clientes")
    String clientes(@RequestParam(required = false) String nome,
                    @PageableDefault(size = 25, sort = "nome") Pageable pageable,
                    @RequestHeader(name = "HX-Request", required = false) String htmx, Model model) {
        model.addAttribute("pagina", clientes.listar(nome, pageable));
        model.addAttribute("nome", nome);
        return htmx != null ? "escritorio/clientes :: tabela" : "escritorio/clientes";
    }

    @PostMapping("/clientes")
    String criarCliente(@Valid @ModelAttribute ClienteRequest r, RedirectAttributes flash) {
        ClienteResponse c = clientes.criar(r);
        flash.addFlashAttribute("sucesso", "Cliente " + c.nome() + " cadastrado.");
        return "redirect:/escritorio/clientes/" + c.id();
    }

    @GetMapping("/clientes/{id}")
    String cliente(@PathVariable Long id, Model model) {
        model.addAttribute("c", clientes.buscar(id));
        model.addAttribute("ordens", ordens.listar(FiltroOrdens.doCliente(id),
                PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "criadoEm"))).getContent());
        model.addAttribute("equipamentos", estoque.equipamentos(
                new FiltroEquipamentos(null, null, null, null, null, id), PageRequest.of(0, 50)).getContent());
        return "escritorio/cliente";
    }

    @PostMapping("/clientes/{id}")
    String atualizarCliente(@PathVariable Long id, @Valid @ModelAttribute ClienteRequest r, RedirectAttributes flash) {
        clientes.atualizar(id, r);
        flash.addFlashAttribute("sucesso", "Dados do cliente atualizados.");
        return "redirect:/escritorio/clientes/" + id;
    }

    @GetMapping("/tecnicos")
    String tecnicos(Model model) {
        model.addAttribute("tecnicos", tecnicos.listar());
        return "escritorio/tecnicos";
    }

    @PostMapping("/tecnicos")
    String criarTecnico(@Valid @ModelAttribute NovoTecnicoRequest r, RedirectAttributes flash) {
        TecnicoResponse t = tecnicos.criar(r);
        flash.addFlashAttribute("sucesso", t.nome() + " cadastrado. Ele entra com o e-mail " + t.email() + ".");
        return "redirect:/escritorio/tecnicos";
    }

    @PostMapping("/tecnicos/{id}/ativo")
    String alternarAtivo(@PathVariable Long id, RedirectAttributes flash) {
        TecnicoResponse t = tecnicos.buscar(id);
        tecnicos.atualizar(id, new AtualizarTecnicoRequest(t.nome(), t.telefone(), !t.ativo()));
        flash.addFlashAttribute("sucesso", t.nome() + (t.ativo() ? " desativado." : " reativado."));
        return "redirect:/escritorio/tecnicos";
    }
}
