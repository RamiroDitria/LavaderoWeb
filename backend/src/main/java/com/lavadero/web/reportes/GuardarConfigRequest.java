package com.lavadero.web.reportes;

public record GuardarConfigRequest(String mailDestino, Integer horaCierre, Boolean diarioHabilitado,
                                   Boolean semanalHabilitado) {
}
