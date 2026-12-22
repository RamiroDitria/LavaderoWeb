package com.lavadero.web.ordenes;

/** Qué le pide el empleado al encargado/dueño sobre una orden de trabajo. */
public enum TipoSugerencia {
    MODIFICACION("Modificar"),
    ELIMINACION("Eliminar");

    private final String accion;

    TipoSugerencia(String accion) {
        this.accion = accion;
    }

    /** "Modificar" / "Eliminar", para mostrar en pantalla. */
    public String accion() {
        return accion;
    }
}
