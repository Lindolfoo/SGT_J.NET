package br.com.jnet.sgt.web;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatação para as telas, usada nos templates como {@code @fmt}. */
@Component("fmt")
public class Formatos {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);
    private static final DateTimeFormatter DIA_EXTENSO = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR);

    public String data(LocalDate d) {
        return d == null ? "" : DATA.format(d);
    }

    public String dataHora(Instant i) {
        return i == null ? "" : DATA_HORA.format(i.atZone(FUSO));
    }

    /** "quinta-feira, 18 de dezembro" */
    public String diaPorExtenso(LocalDate d) {
        return d == null ? "" : DIA_EXTENSO.format(d);
    }

    /** "Hoje", "Amanhã", "Ontem" ou a data. */
    public String diaRelativo(LocalDate d) {
        if (d == null) return "";
        LocalDate hoje = hoje();
        if (d.equals(hoje)) return "Hoje";
        if (d.equals(hoje.plusDays(1))) return "Amanhã";
        if (d.equals(hoje.minusDays(1))) return "Ontem";
        return data(d);
    }

    public String saudacao() {
        int hora = LocalTime.now(FUSO).getHour();
        return hora < 12 ? "Bom dia" : hora < 18 ? "Boa tarde" : "Boa noite";
    }

    public String numero(BigDecimal n) {
        if (n == null) return "";
        DecimalFormat f = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(PT_BR));
        return f.format(n);
    }

    public String tamanho(long bytes) {
        return bytes < 1024 * 1024 ? (bytes / 1024) + " KB" : String.format(PT_BR, "%.1f MB", bytes / 1048576.0);
    }

    public String linkTelefone(String telefone) {
        return "tel:" + (telefone == null ? "" : telefone.replaceAll("[^0-9+]", ""));
    }

    public String linkWhatsapp(String telefone) {
        String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
        return "https://wa.me/" + (digitos.length() <= 11 ? "55" + digitos : digitos);
    }

    public String linkMapa(String endereco) {
        return "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(endereco, StandardCharsets.UTF_8);
    }

    public LocalDate hoje() {
        return LocalDate.now(FUSO);
    }
}
