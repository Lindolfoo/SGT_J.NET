package br.com.jnet.sgt.checklist.web;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.checklist.dto.*;
import br.com.jnet.sgt.checklist.servico.AlertaSinalService;
import br.com.jnet.sgt.checklist.servico.ModeloChecklistService;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Checklist: configuração e alertas")
@RestController
@RequestMapping("/api/checklist")
@PreAuthorize("hasRole('ADMIN')")
public class ConfiguracaoChecklistController {

    private final ModeloChecklistService modelos;
    private final AlertaSinalService alertas;

    public ConfiguracaoChecklistController(ModeloChecklistService modelos, AlertaSinalService alertas) {
        this.modelos = modelos;
        this.alertas = alertas;
    }

    @GetMapping("/modelos")
    public List<ModeloChecklistResponse> modelos() {
        return modelos.listar();
    }

    @GetMapping("/modelos/{tipo}")
    public ModeloChecklistResponse modelo(@PathVariable TipoOrdem tipo) {
        return modelos.buscar(tipo);
    }

    @Operation(summary = "Define os itens do checklist de um tipo de ordem")
    @PutMapping("/modelos/{tipo}")
    public ModeloChecklistResponse redefinir(@PathVariable TipoOrdem tipo, @Valid @RequestBody ModeloChecklistRequest r) {
        return modelos.redefinir(tipo, r);
    }

    @GetMapping("/faixa-sinal")
    public FaixaSinalDto faixa() {
        return alertas.faixa();
    }

    @Operation(summary = "Altera a faixa aceitável de sinal óptico (dBm)")
    @PutMapping("/faixa-sinal")
    public FaixaSinalDto alterarFaixa(@Valid @RequestBody FaixaSinalDto r) {
        return alertas.alterarFaixa(r);
    }

    @Operation(summary = "Ordens concluídas com sinal fora da faixa")
    @GetMapping("/alertas")
    public List<AlertaSinalResponse> alertas(@RequestParam(defaultValue = "true") boolean apenasPendentes) {
        return alertas.listar(apenasPendentes);
    }

    @PostMapping("/alertas/{id}/leitura")
    public AlertaSinalResponse marcarComoLido(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return alertas.marcarComoLido(id, UsuarioAutenticado.de(jwt));
    }
}
