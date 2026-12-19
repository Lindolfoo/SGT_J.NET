package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Filtros opcionais da listagem; o período se aplica à data agendada. */
public record FiltroOrdens(
        StatusOrdem status,
        TipoOrdem tipo,
        Long tecnicoId,
        Long clienteId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte) {

    public static FiltroOrdens doCliente(Long clienteId) {
        return new FiltroOrdens(null, null, null, clienteId, null, null);
    }
}
