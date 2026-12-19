package br.com.jnet.sgt.ordens.web;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Ordens de serviço")
@RestController
@RequestMapping("/api/ordens")
public class OrdemServicoController {

    private final OrdemServicoService ordens;

    public OrdemServicoController(OrdemServicoService ordens) {
        this.ordens = ordens;
    }

    @Operation(summary = "Abre uma ordem de serviço (status Aberta)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public OrdemServicoResponse abrir(@Valid @RequestBody AbrirOrdemRequest r, @AuthenticationPrincipal Jwt jwt) {
        return ordens.abrir(r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Lista ordens com filtros por status, tipo, técnico, cliente e período")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<OrdemServicoResponse> listar(
            @ParameterObject FiltroOrdens filtro,
            @ParameterObject @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return ordens.listar(filtro, pageable);
    }

    @Operation(summary = "Agenda do dia de todos os técnicos (ou de um, com tecnicoId)")
    @GetMapping("/agenda")
    @PreAuthorize("hasRole('ADMIN')")
    public List<OrdemServicoResponse> agenda(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) Long tecnicoId) {
        return ordens.agenda(data == null ? LocalDate.now() : data, tecnicoId);
    }

    @Operation(summary = "Agenda do dia do técnico logado")
    @GetMapping("/minha-agenda")
    @PreAuthorize("hasRole('TECNICO')")
    public List<OrdemServicoResponse> minhaAgenda(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @AuthenticationPrincipal Jwt jwt) {
        return ordens.minhaAgenda(data == null ? LocalDate.now() : data, UsuarioAutenticado.de(jwt));
    }

    @GetMapping("/{id}")
    public OrdemServicoResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ordens.buscar(id, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Atribui ou reagenda a ordem para um técnico, data e período")
    @PostMapping("/{id}/atribuicao")
    @PreAuthorize("hasRole('ADMIN')")
    public OrdemServicoResponse atribuir(@PathVariable Long id, @Valid @RequestBody AtribuirOrdemRequest r,
                                         @AuthenticationPrincipal Jwt jwt) {
        return ordens.atribuir(id, r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Avança a execução: Em andamento ou Concluída (técnico só nas próprias ordens)")
    @PostMapping("/{id}/status")
    public OrdemServicoResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody AlterarStatusRequest r,
                                              @AuthenticationPrincipal Jwt jwt) {
        return ordens.alterarStatus(id, r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Cancela a ordem; o motivo é obrigatório")
    @PostMapping("/{id}/cancelamento")
    @PreAuthorize("hasRole('ADMIN')")
    public OrdemServicoResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelarOrdemRequest r,
                                         @AuthenticationPrincipal Jwt jwt) {
        return ordens.cancelar(id, r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Reabre uma ordem concluída criando uma nova ordem ligada a ela")
    @PostMapping("/{id}/reabertura")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public OrdemServicoResponse reabrir(@PathVariable Long id, @Valid @RequestBody(required = false) ReabrirOrdemRequest r,
                                        @AuthenticationPrincipal Jwt jwt) {
        return ordens.reabrir(id, r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Quem mudou o status da ordem e quando")
    @GetMapping("/{id}/historico")
    public List<HistoricoStatusResponse> historico(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ordens.historico(id, UsuarioAutenticado.de(jwt));
    }
}
