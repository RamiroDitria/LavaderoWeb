package com.lavadero.web.reportes;

public record ConfigReporteDto(String mailDestino, int horaCierre, boolean diarioHabilitado,
                               boolean semanalHabilitado, boolean mailDePlataformaConfigurado) {

    public static ConfigReporteDto de(ConfigReporte config, boolean mailDePlataformaConfigurado) {
        return new ConfigReporteDto(config.getMailDestino(), config.getHoraCierre(), config.isDiarioHabilitado(),
                config.isSemanalHabilitado(), mailDePlataformaConfigurado);
    }
}
