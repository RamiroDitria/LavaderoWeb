package com.lavadero.web.importador;

import java.util.List;

public record ResultadoImportacion(
        boolean simulacion,
        int clientes,
        int vehiculos,
        int servicios,
        int ordenes,
        List<String> avisos) {
}
