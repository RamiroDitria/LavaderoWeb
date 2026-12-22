package com.lavadero.web.lavaderos;

public record LavaderoDto(Long id, String nombre, String slug, boolean qrHabilitado) {

    public static LavaderoDto de(Lavadero lavadero) {
        return new LavaderoDto(lavadero.getId(), lavadero.getNombre(), lavadero.getSlug(), lavadero.isQrHabilitado());
    }
}
