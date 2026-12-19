package br.com.jnet.sgt.estoque.web;

import br.com.jnet.sgt.estoque.dto.AtualizarTipoItemRequest;
import br.com.jnet.sgt.estoque.dto.TipoItemRequest;
import br.com.jnet.sgt.estoque.dto.TipoItemResponse;
import br.com.jnet.sgt.estoque.servico.TipoItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Estoque: tipos de item")
@RestController
@RequestMapping("/api/estoque/tipos-item")
public class TipoItemController {

    private final TipoItemService tipos;

    public TipoItemController(TipoItemService tipos) {
        this.tipos = tipos;
    }

    @Operation(summary = "Cadastra equipamento (por número de série) ou material (por quantidade)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TipoItemResponse criar(@Valid @RequestBody TipoItemRequest r) {
        return tipos.criar(r);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TipoItemResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarTipoItemRequest r) {
        return tipos.atualizar(id, r);
    }

    @Operation(summary = "Lista os tipos de item (técnicos usam para informar materiais gastos)")
    @GetMapping
    public List<TipoItemResponse> listar() {
        return tipos.listar();
    }
}
