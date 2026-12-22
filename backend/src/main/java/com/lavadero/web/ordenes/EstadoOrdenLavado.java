package com.lavadero.web.ordenes;

/** Estados de una orden de lavado y transiciones permitidas. */
public enum EstadoOrdenLavado {
    EN_ESPERA,
    LAVANDO,
    LISTO,
    COBRADO_RETIRADO;

    public boolean puedePasarA(EstadoOrdenLavado destino) {
        return switch (this) {
            case EN_ESPERA -> destino == LAVANDO;
            case LAVANDO -> destino == LISTO;
            case LISTO -> destino == COBRADO_RETIRADO;
            case COBRADO_RETIRADO -> false;
        };
    }
}
