package com.lavadero.web.ordenes;

public enum EstadoSugerencia {
    /** Esperando que el encargado/dueño la vea. */
    PENDIENTE,
    /** Se modificó o eliminó la orden como pedía. */
    APLICADA,
    /** Se decidió no hacer el cambio. */
    DESCARTADA
}
