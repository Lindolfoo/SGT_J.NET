package br.com.jnet.sgt.estoque.web;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.estoque.dto.*;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import br.com.jnet.sgt.estoque.servico.MovimentacaoService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Estoque: movimentações")
@RestController
@RequestMapping("/api/estoque")
@PreAuthorize("hasRole('ADMIN')")
public class MovimentacaoController {

    private final MovimentacaoService movimentacoes;
    private final ConsultaEstoqueService consultas;

    public MovimentacaoController(MovimentacaoService movimentacoes, ConsultaEstoqueService consultas) {
        this.movimentacoes = movimentacoes;
        this.consultas = consultas;
    }

    @Operation(summary = "Entrada de compra no almoxarifado")
    @PostMapping("/entradas")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MovimentacaoResponse> entrada(@Valid @RequestBody EntradaRequest r, @AuthenticationPrincipal Jwt jwt) {
        return movimentacoes.entrada(r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Saída do almoxarifado para o técnico")
    @PostMapping("/saidas")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MovimentacaoResponse> saida(@Valid @RequestBody TransferenciaTecnicoRequest r,
                                            @AuthenticationPrincipal Jwt jwt) {
        return movimentacoes.saidaParaTecnico(r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Devolução do técnico ao almoxarifado")
    @PostMapping("/devolucoes")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MovimentacaoResponse> devolucao(@Valid @RequestBody TransferenciaTecnicoRequest r,
                                                @AuthenticationPrincipal Jwt jwt) {
        return movimentacoes.devolucaoDoTecnico(r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Retirada de equipamento do cliente de volta ao almoxarifado")
    @PostMapping("/retiradas")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResponse retirada(@Valid @RequestBody RetiradaRequest r, @AuthenticationPrincipal Jwt jwt) {
        return movimentacoes.retirada(r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Histórico de movimentações com filtros")
    @GetMapping("/movimentacoes")
    public Page<MovimentacaoResponse> listar(
            @ParameterObject FiltroMovimentacoes filtro,
            @ParameterObject @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC, size = 50) Pageable pageable) {
        return consultas.movimentacoes(filtro, pageable);
    }
}
