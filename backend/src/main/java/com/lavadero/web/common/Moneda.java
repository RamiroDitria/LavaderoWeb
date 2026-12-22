package com.lavadero.web.common;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formatea montos como se leen en Argentina: $160.000 o $1.234,50. */
public final class Moneda {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    private Moneda() {
    }

    public static String formatear(BigDecimal monto) {
        BigDecimal valor = monto == null ? BigDecimal.ZERO : monto;
        NumberFormat formato = NumberFormat.getNumberInstance(ES_AR);
        boolean sinCentavos = valor.stripTrailingZeros().scale() <= 0;
        formato.setMinimumFractionDigits(sinCentavos ? 0 : 2);
        formato.setMaximumFractionDigits(sinCentavos ? 0 : 2);
        return "$" + formato.format(valor);
    }
}
