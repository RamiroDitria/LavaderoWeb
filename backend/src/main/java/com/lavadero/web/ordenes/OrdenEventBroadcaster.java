package com.lavadero.web.ordenes;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Avisa a los tableros abiertos de un lavadero que algo cambió (Server-Sent Events), para que se
 * actualicen solos sin refrescar la página. El payload es solo una señal — el cliente reacciona
 * reconsultando el tablero y los contadores, no parseando el evento.
 */
@Component
public class OrdenEventBroadcaster {

    private final Map<Long, List<SseEmitter>> emittersPorLavadero = new ConcurrentHashMap<>();

    public SseEmitter suscribir(Long lavaderoId) {
        SseEmitter emitter = new SseEmitter(0L);
        List<SseEmitter> emitters = emittersPorLavadero.computeIfAbsent(lavaderoId, id -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);
        Runnable eliminar = () -> emitters.remove(emitter);
        emitter.onCompletion(eliminar);
        emitter.onTimeout(eliminar);
        emitter.onError(ex -> eliminar.run());
        return emitter;
    }

    public void emitir(Long lavaderoId) {
        List<SseEmitter> emitters = emittersPorLavadero.get(lavaderoId);
        if (emitters == null) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("actualizar").data("tablero"));
            } catch (Exception ex) {
                emitter.complete();
                emitters.remove(emitter);
            }
        }
    }
}
