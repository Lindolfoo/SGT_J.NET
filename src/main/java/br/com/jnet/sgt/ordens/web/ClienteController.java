package br.com.jnet.sgt.ordens.web;

import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.servico.ClienteService;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Clientes")
@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasRole('ADMIN')")
public class ClienteController {

    private final ClienteService clientes;
    private final OrdemServicoService ordens;

    public ClienteController(ClienteService clientes, OrdemServicoService ordens) {
        this.clientes = clientes;
        this.ordens = ordens;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse criar(@Valid @RequestBody ClienteRequest r) {
        return clientes.criar(r);
    }

    @PutMapping("/{id}")
    public ClienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest r) {
        return clientes.atualizar(id, r);
    }

    @GetMapping("/{id}")
    public ClienteResponse buscar(@PathVariable Long id) {
        return clientes.buscar(id);
    }

    @Operation(summary = "Lista clientes, com busca opcional por nome")
    @GetMapping
    public Page<ClienteResponse> listar(@RequestParam(required = false) String nome,
                                        @ParameterObject @PageableDefault(sort = "nome") Pageable pageable) {
        return clientes.listar(nome, pageable);
    }

    @Operation(summary = "Histórico de ordens do cliente, da mais recente para a mais antiga")
    @GetMapping("/{id}/ordens")
    public Page<OrdemServicoResponse> historicoDeOrdens(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        clientes.buscar(id);
        return ordens.listar(FiltroOrdens.doCliente(id), pageable);
    }
}
