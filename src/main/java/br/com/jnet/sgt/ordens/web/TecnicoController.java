package br.com.jnet.sgt.ordens.web;

import br.com.jnet.sgt.ordens.dto.AtualizarTecnicoRequest;
import br.com.jnet.sgt.ordens.dto.NovoTecnicoRequest;
import br.com.jnet.sgt.ordens.dto.TecnicoResponse;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Técnicos")
@RestController
@RequestMapping("/api/tecnicos")
@PreAuthorize("hasRole('ADMIN')")
public class TecnicoController {

    private final TecnicoService tecnicos;

    public TecnicoController(TecnicoService tecnicos) {
        this.tecnicos = tecnicos;
    }

    @Operation(summary = "Cadastra o técnico e cria o login dele")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TecnicoResponse criar(@Valid @RequestBody NovoTecnicoRequest r) {
        return tecnicos.criar(r);
    }

    @PutMapping("/{id}")
    public TecnicoResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarTecnicoRequest r) {
        return tecnicos.atualizar(id, r);
    }

    @GetMapping
    public List<TecnicoResponse> listar() {
        return tecnicos.listar();
    }

    @GetMapping("/{id}")
    public TecnicoResponse buscar(@PathVariable Long id) {
        return tecnicos.buscar(id);
    }
}
