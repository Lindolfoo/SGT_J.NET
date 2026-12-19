package br.com.jnet.sgt.web;

import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.checklist.servico.AlertaSinalService;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dto.FiltroOrdens;
import br.com.jnet.sgt.ordens.dto.OrdemServicoResponse;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Painel do escritório: o dia em uma tela. */
@Controller
@RequestMapping("/escritorio")
class EscritorioController {

    private final OrdemServicoService ordens;
    private final AlertaSinalService alertas;
    private final ConsultaEstoqueService estoque;
    private final Formatos fmt;

    EscritorioController(OrdemServicoService ordens, AlertaSinalService alertas, ConsultaEstoqueService estoque,
                         Formatos fmt) {
        this.ordens = ordens;
        this.alertas = alertas;
        this.estoque = estoque;
        this.fmt = fmt;
    }

    @GetMapping
    String painel(Model model) {
        LocalDate hoje = fmt.hoje();
        List<OrdemServicoResponse> agenda = ordens.agenda(hoje, null);
        Map<String, List<OrdemServicoResponse>> porTecnico = new LinkedHashMap<>();
        agenda.forEach(o -> porTecnico.computeIfAbsent(o.tecnicoNome(), k -> new java.util.ArrayList<>()).add(o));

        var primeiras = PageRequest.of(0, 6, Sort.by("criadoEm"));
        var aguardando = ordens.listar(filtroStatus(StatusOrdem.ABERTA), primeiras);

        model.addAttribute("hoje", hoje);
        model.addAttribute("agendaPorTecnico", porTecnico);
        model.addAttribute("aguardando", aguardando);
        model.addAttribute("agendadasHoje", agenda.stream().filter(o -> o.status() == StatusOrdem.AGENDADA).count());
        model.addAttribute("emAndamento", agenda.stream().filter(o -> o.status() == StatusOrdem.EM_ANDAMENTO).count());
        model.addAttribute("alertasSinal", alertas.listar(true));
        model.addAttribute("estoqueBaixo", estoque.alertasDeEstoqueMinimo());
        return "escritorio/painel";
    }

    @PostMapping("/alertas/{id}/lido")
    String marcarAlertaComoLido(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado eu) {
        alertas.marcarComoLido(id, eu.autenticado());
        return "redirect:/escritorio";
    }

    private static FiltroOrdens filtroStatus(StatusOrdem status) {
        return new FiltroOrdens(status, null, null, null, null, null);
    }
}
