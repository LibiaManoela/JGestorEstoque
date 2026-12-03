package br.com.estoque.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class FormatadorData {
    private static final ZoneId FUSO_LOCAL = ZoneId.systemDefault();
    private static final DateTimeFormatter FORMATO_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FormatadorData() {
    }

    public static String formatar(String valor) {
        if (valor == null || valor.isBlank()) {
            return "—";
        }

        try {
            return OffsetDateTime.parse(valor)
                    .atZoneSameInstant(FUSO_LOCAL)
                    .format(FORMATO_DATA_HORA);
        } catch (DateTimeParseException ignorado) {
            try {
                return Instant.parse(valor)
                        .atZone(FUSO_LOCAL)
                        .format(FORMATO_DATA_HORA);
            } catch (DateTimeParseException tambemIgnorado) {
                try {
                    return LocalDateTime.parse(valor).format(FORMATO_DATA_HORA);
                } catch (DateTimeParseException dataHoraInvalida) {
                    try {
                        return LocalDate.parse(valor).format(FORMATO_DATA);
                    } catch (DateTimeParseException dataInvalida) {
                        return valor;
                    }
                }
            }
        }
    }

    public static LocalDate paraDataLocal(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            return OffsetDateTime.parse(valor)
                    .atZoneSameInstant(FUSO_LOCAL)
                    .toLocalDate();
        } catch (DateTimeParseException ignorado) {
            try {
                return Instant.parse(valor).atZone(FUSO_LOCAL).toLocalDate();
            } catch (DateTimeParseException tambemIgnorado) {
                try {
                    return LocalDateTime.parse(valor).toLocalDate();
                } catch (DateTimeParseException dataHoraInvalida) {
                    try {
                        return LocalDate.parse(valor);
                    } catch (DateTimeParseException dataInvalida) {
                        return null;
                    }
                }
            }
        }
    }
}
