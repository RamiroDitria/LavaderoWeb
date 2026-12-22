package com.lavadero.web.notificaciones;

public class NotificacionEnvioException extends RuntimeException {

    public NotificacionEnvioException(String mensaje) {
        super(mensaje);
    }

    public NotificacionEnvioException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
