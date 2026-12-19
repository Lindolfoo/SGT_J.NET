package br.com.jnet.sgt.checklist.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record FaixaSinalDto(
        @NotNull @DecimalMin("-50") @DecimalMax("10") @Digits(integer = 3, fraction = 2) BigDecimal minimoDbm,
        @NotNull @DecimalMin("-50") @DecimalMax("10") @Digits(integer = 3, fraction = 2) BigDecimal maximoDbm) {
}
