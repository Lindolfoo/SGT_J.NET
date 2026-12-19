package br.com.jnet.sgt.estoque.web;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.estoque.dto.*;
import br.com.jnet.sgt.estoque.servico.ConsultaEstoqueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Estoque: consultas")
@RestController
@RequestMapping("/api/estoque")
public class ConsultaEstoqueController {

    private final ConsultaEstoqueService consultas;

    public ConsultaEstoqueController(ConsultaEstoqueService consultas) {
        this.consultas = consultas;
    }

    @Operation(summary = "Saldo de cada item no almoxarifado e com os técnicos")
    @GetMapping("/saldos")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SaldoItemResponse> saldos() {
        return consultas.saldos();
    }

    @Operation(summary = "Itens abaixo do estoque mínimo no almoxarifado")
    @GetMapping("/alertas")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SaldoItemResponse> alertas() {
        return consultas.alertasDeEstoqueMinimo();
    }

    @Operation(summary = "Equipamentos e materiais sob responsabilidade de um técnico")
    @GetMapping("/tecnicos/{tecnicoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public EstoqueTecnicoResponse doTecnico(@PathVariable Long tecnicoId) {
        return consultas.doTecnico(tecnicoId);
    }

    @Operation(summary = "O que o técnico logado tem consigo")
    @GetMapping("/meu-estoque")
    @PreAuthorize("hasRole('TECNICO')")
    public EstoqueTecnicoResponse meuEstoque(@AuthenticationPrincipal Jwt jwt) {
        return consultas.doUsuario(UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Busca equipamentos por número de série, tipo, local, estado, técnico ou cliente")
    @GetMapping("/equipamentos")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<EquipamentoResponse> equipamentos(@ParameterObject FiltroEquipamentos filtro,
                                                  @ParameterObject @PageableDefault(sort = "numeroSerie") Pageable pageable) {
        return consultas.equipamentos(filtro, pageable);
    }

    @Operation(summary = "Rastreio de um equipamento: todas as movimentações, da compra até hoje")
    @GetMapping("/equipamentos/{numeroSerie}/movimentacoes")
    @PreAuthorize("hasRole('ADMIN')")
    public List<MovimentacaoResponse> rastreio(@PathVariable String numeroSerie) {
        return consultas.rastreio(numeroSerie);
    }
}
