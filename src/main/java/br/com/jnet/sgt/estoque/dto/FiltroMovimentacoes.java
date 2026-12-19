package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.TipoMovimentacao;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record FiltroMovimentacoes(
        TipoMovimentacao tipo,
        Long tipoItemId,
        Long tecnicoId,
        Long ordemServicoId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte) {
}
