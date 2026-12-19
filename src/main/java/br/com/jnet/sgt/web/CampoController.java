package br.com.jnet.sgt.web;

import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;
import br.com.jnet.sgt.checklist.dto.PreencherChecklistRequest;
import br.com.jnet.sgt.checklist.servico.ChecklistService;
import br.com.jnet.sgt.checklist.servico.FotoService;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dto.AlterarStatusRequest;
import br.com.jnet.sgt.ordens.dto.MaterialUsado;
import br.com.jnet.sgt.ordens.dto.OrdemServicoResponse;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Telas do técnico, pensadas para o celular. */
@Controller
@RequestMapping("/campo")
class CampoController {

    private final OrdemServicoService ordens;
    private final ChecklistService checklists;
    private final FotoService fotos;
    private final ConsultaEstoqueService estoque;
    private final Formatos fmt;

    CampoController(OrdemServicoService ordens, ChecklistService checklists, FotoService fotos,
                    ConsultaEstoqueService estoque, Formatos fmt) {
        this.ordens = ordens;
        this.checklists = checklists;
        this.fotos = fotos;
        this.estoque = estoque;
        this.fmt = fmt;
    }

    @GetMapping
    String inicio() {
        return "redirect:/campo/agenda";
    }

    @GetMapping("/agenda")
    String agenda(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                  @AuthenticationPrincipal UsuarioLogado eu, Model model) {
        LocalDate dia = data == null ? fmt.hoje() : data;
        List<OrdemServicoResponse> lista = ordens.minhaAgenda(dia, eu.autenticado());
        model.addAttribute("dia", dia);
        model.addAttribute("ordens", lista);
        model.addAttribute("feitas", lista.stream().filter(o -> o.status() == StatusOrdem.CONCLUIDA).count());
        return "campo/agenda";
    }

    @GetMapping("/ordens/{id}")
    String ordem(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu, Model model) {
        var quem = eu.autenticado();
        OrdemServicoResponse o = ordens.buscar(id, quem);
        model.addAttribute("o", o);
        model.addAttribute("tiposFoto", List.of(TipoFoto.CTO, TipoFoto.PONTO_TERMINACAO, TipoFoto.EQUIPAMENTO,
                TipoFoto.ASSINATURA, TipoFoto.OUTRA));
        if (o.status() == StatusOrdem.EM_ANDAMENTO || o.status() == StatusOrdem.CONCLUIDA) {
            model.addAttribute("checklist", checklists.visualizar(id, quem));
            model.addAttribute("fotos", fotos.listar(id, quem));
        }
        if (o.status() == StatusOrdem.EM_ANDAMENTO) {
            model.addAttribute("meuEstoque", estoque.doUsuario(quem));
        }
        return "campo/ordem";
    }

    @PostMapping("/ordens/{id}/iniciar")
    String iniciar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu) {
        ordens.alterarStatus(id, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, "Técnico chegou ao local"),
                eu.autenticado());
        return "redirect:/campo/ordens/" + id;
    }

    /** Salva o checklist a cada alteração (HTMX) e devolve o quadro de pendências atualizado. */
    @PostMapping("/ordens/{id}/checklist")
    String salvarChecklist(@PathVariable Long id,
                           @RequestParam(required = false) List<Long> itensMarcados,
                           @RequestParam(required = false) BigDecimal sinalOpticoDbm,
                           @RequestParam(required = false) BigDecimal velocidadeMbps,
                           @RequestParam(required = false) String nomeCliente,
                           @RequestHeader(name = "HX-Request", required = false) String htmx,
                           @AuthenticationPrincipal UsuarioLogado eu, Model model) {
        var checklist = checklists.preencher(id, new PreencherChecklistRequest(itensMarcados, sinalOpticoDbm,
                velocidadeMbps, nomeCliente), eu.autenticado());
        if (htmx == null) {
            return "redirect:/campo/ordens/" + id + "#checklist";
        }
        model.addAttribute("checklist", checklist);
        return "campo/ordem :: pendencias";
    }

    @GetMapping("/ordens/{id}/pendencias")
    String pendencias(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu, Model model) {
        model.addAttribute("checklist", checklists.visualizar(id, eu.autenticado()));
        return "campo/ordem :: pendencias";
    }

    @PostMapping("/ordens/{id}/fotos")
    String enviarFoto(@PathVariable Long id, @RequestParam TipoFoto tipo, @RequestParam MultipartFile arquivo,
                      @RequestHeader(name = "HX-Request", required = false) String htmx,
                      @AuthenticationPrincipal UsuarioLogado eu, Model model) throws IOException {
        var quem = eu.autenticado();
        fotos.enviar(id, tipo, arquivo.getBytes(), quem);
        if (htmx == null) {
            return "redirect:/campo/ordens/" + id + "#fotos";
        }
        model.addAttribute("o", ordens.buscar(id, quem));
        model.addAttribute("fotos", fotos.listar(id, quem));
        return "campo/ordem :: galeria";
    }

    @PostMapping("/ordens/{id}/fotos/{fotoId}/remover")
    String removerFoto(@PathVariable Long id, @PathVariable Long fotoId, @AuthenticationPrincipal UsuarioLogado eu) {
        fotos.remover(id, fotoId, eu.autenticado());
        return "redirect:/campo/ordens/" + id + "#fotos";
    }

    /**
     * Conclui a ordem com os equipamentos instalados e os materiais gastos. Os materiais
     * chegam como campos "material[ID]" com a quantidade usada.
     */
    @PostMapping("/ordens/{id}/concluir")
    String concluir(@PathVariable Long id,
                    @RequestParam(required = false) List<String> equipamentos,
                    @RequestParam Map<String, String> campos,
                    @AuthenticationPrincipal UsuarioLogado eu, RedirectAttributes flash) {
        List<MaterialUsado> materiais = new ArrayList<>();
        campos.forEach((nome, valor) -> {
            if (nome.startsWith("material[") && valor != null && !valor.isBlank()) {
                BigDecimal qtd = new BigDecimal(valor.replace(',', '.'));
                if (qtd.signum() > 0) {
                    materiais.add(new MaterialUsado(Long.valueOf(nome.substring(9, nome.length() - 1)), qtd));
                }
            }
        });
        ordens.alterarStatus(id, new AlterarStatusRequest(StatusOrdem.CONCLUIDA, null,
                equipamentos == null ? List.of() : equipamentos, List.of(), materiais), eu.autenticado());
        flash.addFlashAttribute("sucesso", "Ordem #" + id + " concluída. Bom trabalho!");
        return "redirect:/campo/agenda";
    }

    @GetMapping("/estoque")
    String meuEstoque(@AuthenticationPrincipal UsuarioLogado eu, Model model) {
        model.addAttribute("estoque", estoque.doUsuario(eu.autenticado()));
        return "campo/estoque";
    }
}
