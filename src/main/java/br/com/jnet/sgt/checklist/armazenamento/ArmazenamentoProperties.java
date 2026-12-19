package br.com.jnet.sgt.checklist.armazenamento;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.armazenamento")
public record ArmazenamentoProperties(
        @NotBlank String endpoint,
        @NotBlank String regiao,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey) {
}
