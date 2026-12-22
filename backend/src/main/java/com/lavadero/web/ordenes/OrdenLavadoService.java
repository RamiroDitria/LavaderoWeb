package com.lavadero.web.ordenes;

import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.clientes.Cliente;
import com.lavadero.web.clientes.ClienteService;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.servicios.ServicioService;
import com.lavadero.web.vehiculos.Vehiculo;
import com.lavadero.web.vehiculos.VehiculoService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Flujo de una orden de trabajo, recortado del escritorio (sin WhatsApp ni ingreso por QR — eso
 * llega en pasos posteriores del PLAN.md):
 * <ol>
 *   <li>Llega un auto: se registra la patente (si no existe se da de alta cliente + vehículo) con
 *       sus servicios → EN_ESPERA.</li>
 *   <li>Se empieza el trabajo → LAVANDO.</li>
 *   <li>Se marca como finalizada → LISTO.</li>
 *   <li>Se cobra (Efectivo/Transferencia) → COBRADO_RETIRADO, y la orden sale del tablero.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class OrdenLavadoService {

    private static final List<EstadoOrdenLavado> ESTADOS_TABLERO =
            List.of(EstadoOrdenLavado.EN_ESPERA, EstadoOrdenLavado.LAVANDO, EstadoOrdenLavado.LISTO);

    private final OrdenLavadoRepository ordenRepository;
    private final VehiculoService vehiculoService;
    private final ClienteService clienteService;
    private final ServicioService servicioService;
    private final ServicioRepository servicioRepository;
    private final SugerenciaOrdenRepository sugerenciaRepository;
    private final TenantContext tenantContext;
    private final OrdenEventBroadcaster broadcaster;

    @Transactional
    public OrdenDto registrarIngreso(NuevoIngresoRequest ingreso) {
        if (ingreso.servicioIds().isEmpty()) {
            throw ServiceException.reglaNegocio("SIN_SERVICIOS", "Hay que elegir al menos un servicio");
        }
        Vehiculo vehiculo = vehiculoService.buscarPorPatente(ingreso.patente())
                .orElseGet(() -> darDeAltaVehiculo(ingreso));

        Long lavaderoId = tenantContext.lavaderoId();
        if (ordenRepository.existsByVehiculoIdAndEstadoNot(vehiculo.getId(), EstadoOrdenLavado.COBRADO_RETIRADO)) {
            throw ServiceException.conflicto("ORDEN_ABIERTA",
                    "El vehículo " + vehiculo.getPatente() + " ya tiene una orden abierta");
        }

        OrdenLavado orden = new OrdenLavado();
        orden.setLavaderoId(lavaderoId);
        orden.setVehiculoId(vehiculo.getId());
        orden.setEstado(EstadoOrdenLavado.EN_ESPERA);
        orden.setFechaIngreso(LocalDateTime.now());
        orden.setOperadorRegistro(tenantContext.username());
        asignarServicios(orden, vehiculo, ingreso.servicioIds());
        ordenRepository.save(orden);
        broadcaster.emitir(lavaderoId);
        return aDto(orden, vehiculo);
    }

    private Vehiculo darDeAltaVehiculo(NuevoIngresoRequest ingreso) {
        if (ingreso.tipo() == null) {
            throw ServiceException.reglaNegocio("VEHICULO_SIN_TIPO", "Falta el tipo de vehículo");
        }
        Cliente cliente = clienteService.buscarPorTelefono(ingreso.telefono()).orElseGet(() -> {
            if (ingreso.apellido() == null || ingreso.apellido().isBlank()) {
                throw ServiceException.reglaNegocio("CLIENTE_SIN_APELLIDO", "El cliente necesita un apellido");
            }
            return clienteService.crear(ingreso.nombre(), ingreso.apellido(), ingreso.telefono(), ingreso.email());
        });
        return vehiculoService.crear(ingreso.patente(), ingreso.tipo(), cliente.getId());
    }

    private void asignarServicios(OrdenLavado orden, Vehiculo vehiculo, List<Long> servicioIds) {
        orden.getServicios().clear();
        for (Long servicioId : servicioIds) {
            Servicio servicio = servicioService.obtener(servicioId);
            if (!servicio.isActivo()) {
                throw ServiceException.reglaNegocio("SERVICIO_INACTIVO",
                        "El servicio " + servicio.getNombre() + " está dado de baja");
            }
            OrdenLavadoServicio item = new OrdenLavadoServicio();
            item.setServicioId(servicio.getId());
            item.setPrecioAplicado(servicio.precioPara(vehiculo.getTipo()));
            orden.agregarServicio(item);
        }
    }

    @Transactional
    public OrdenDto iniciarLavado(Long ordenId) {
        OrdenLavado orden = obtenerEntidad(ordenId);
        orden.cambiarEstado(EstadoOrdenLavado.LAVANDO);
        orden.setFechaInicio(LocalDateTime.now());
        ordenRepository.save(orden);
        broadcaster.emitir(orden.getLavaderoId());
        return aDto(orden);
    }

    @Transactional
    public OrdenDto finalizarLavado(Long ordenId) {
        OrdenLavado orden = obtenerEntidad(ordenId);
        orden.cambiarEstado(EstadoOrdenLavado.LISTO);
        orden.setFechaListo(LocalDateTime.now());
        ordenRepository.save(orden);
        broadcaster.emitir(orden.getLavaderoId());
        return aDto(orden);
    }

    @Transactional
    public OrdenDto cobrar(Long ordenId, MedioPago medioPago) {
        if (medioPago == null) {
            throw ServiceException.reglaNegocio("SIN_MEDIO_PAGO", "Elegí el tipo de pago (Efectivo o Transferencia)");
        }
        OrdenLavado orden = obtenerEntidad(ordenId);
        orden.cambiarEstado(EstadoOrdenLavado.COBRADO_RETIRADO);
        orden.setMedioPago(medioPago);
        orden.setFechaCobro(LocalDateTime.now());
        orden.setEncargadoCobro(tenantContext.username());
        ordenRepository.save(orden);
        broadcaster.emitir(orden.getLavaderoId());
        return aDto(orden);
    }

    /**
     * El dueño/encargado cambia los servicios de una orden que todavía no se cobró (los precios
     * se recalculan con la lista actual). Resuelve las sugerencias de modificación pendientes.
     */
    @Transactional
    public OrdenDto modificarServicios(Long ordenId, List<Long> servicioIds) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        if (servicioIds == null || servicioIds.isEmpty()) {
            throw ServiceException.reglaNegocio("SIN_SERVICIOS", "Hay que elegir al menos un servicio");
        }
        OrdenLavado orden = obtenerEntidad(ordenId);
        if (orden.getEstado() == EstadoOrdenLavado.COBRADO_RETIRADO) {
            throw ServiceException.conflicto("ORDEN_CERRADA", "No se puede modificar una orden ya cobrada");
        }
        Vehiculo vehiculo = vehiculoService.obtener(orden.getVehiculoId());
        asignarServicios(orden, vehiculo, servicioIds);
        resolverSugerencias(orden, TipoSugerencia.MODIFICACION);
        ordenRepository.save(orden);
        broadcaster.emitir(orden.getLavaderoId());
        return aDto(orden, vehiculo);
    }

    /** El dueño/encargado elimina una orden (por ejemplo, cargada por error). */
    @Transactional
    public void eliminar(Long ordenId) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        OrdenLavado orden = obtenerEntidad(ordenId);
        Long lavaderoId = orden.getLavaderoId();
        sugerenciaRepository.deleteAll(sugerenciaRepository.findByOrdenId(ordenId));
        ordenRepository.delete(orden);
        broadcaster.emitir(lavaderoId);
    }

    private void resolverSugerencias(OrdenLavado orden, TipoSugerencia tipo) {
        String resolutor = tenantContext.username();
        LocalDateTime ahora = LocalDateTime.now();
        sugerenciaRepository.findByOrdenIdAndEstado(orden.getId(), EstadoSugerencia.PENDIENTE).stream()
                .filter(s -> s.getTipo() == tipo)
                .forEach(s -> {
                    s.setEstado(EstadoSugerencia.APLICADA);
                    s.setResueltoPor(resolutor);
                    s.setFechaResolucion(ahora);
                });
    }

    /** Historial de órdenes por fecha de ingreso y, opcionalmente, patente (solo dueño/encargado). */
    public List<OrdenDto> historial(LocalDate desde, LocalDate hasta, String patente) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        if (desde == null || hasta == null) {
            throw ServiceException.reglaNegocio("FECHAS_INCOMPLETAS", "Elegí las dos fechas");
        }
        if (hasta.isBefore(desde)) {
            throw ServiceException.reglaNegocio("FECHAS_INVERTIDAS", "La fecha 'desde' es posterior a la fecha 'hasta'");
        }
        Long lavaderoId = tenantContext.lavaderoId();
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();
        List<OrdenLavado> ordenes;
        if (patente != null && !patente.isBlank()) {
            Optional<Vehiculo> vehiculo = vehiculoService.buscarPorPatente(patente);
            if (vehiculo.isEmpty()) {
                return List.of();
            }
            ordenes = ordenRepository.findByLavaderoIdAndVehiculoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThanOrderByFechaIngresoDesc(
                    lavaderoId, vehiculo.get().getId(), inicio, fin);
        } else {
            ordenes = ordenRepository.findByLavaderoIdAndFechaIngresoGreaterThanEqualAndFechaIngresoLessThanOrderByFechaIngresoDesc(
                    lavaderoId, inicio, fin);
        }
        return ordenes.stream().map(this::aDto).toList();
    }

    public List<OrdenDto> tablero() {
        return ordenRepository.findByLavaderoIdAndEstadoInOrderByFechaIngresoAsc(tenantContext.lavaderoId(), ESTADOS_TABLERO)
                .stream()
                .map(this::aDto)
                .toList();
    }

    public ContadoresDto contadores() {
        LocalDateTime inicioDeHoy = LocalDate.now().atStartOfDay();
        Long lavaderoId = tenantContext.lavaderoId();
        long autosIngresadosHoy = ordenRepository.countByLavaderoIdAndFechaIngresoGreaterThanEqual(lavaderoId, inicioDeHoy);
        long serviciosRealizadosHoy = ordenRepository.countByLavaderoIdAndFechaCobroGreaterThanEqual(lavaderoId, inicioDeHoy);
        return new ContadoresDto(autosIngresadosHoy, serviciosRealizadosHoy);
    }

    OrdenLavado obtenerEntidad(Long id) {
        OrdenLavado orden = ordenRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("ORDEN_NO_ENCONTRADA", "No existe la orden " + id));
        if (!orden.getLavaderoId().equals(tenantContext.lavaderoId())) {
            throw ServiceException.noEncontrado("ORDEN_NO_ENCONTRADA", "No existe la orden " + id);
        }
        return orden;
    }

    private OrdenDto aDto(OrdenLavado orden) {
        return aDto(orden, vehiculoService.obtener(orden.getVehiculoId()));
    }

    private OrdenDto aDto(OrdenLavado orden, Vehiculo vehiculo) {
        Cliente cliente = clienteService.obtener(vehiculo.getClienteId());
        List<ServicioAplicadoDto> servicios = orden.getServicios().stream()
                .map(item -> new ServicioAplicadoDto(item.getServicioId(), nombreServicio(item.getServicioId()), item.getPrecioAplicado()))
                .toList();
        return new OrdenDto(orden.getId(), vehiculo.getPatente(), vehiculo.getTipo(), cliente.getNombreCompleto(),
                orden.getEstado(), orden.getFechaIngreso(), orden.getFechaCobro(), orden.getMedioPago(),
                servicios, orden.total());
    }

    private String nombreServicio(Long servicioId) {
        return servicioRepository.findById(servicioId).map(Servicio::getNombre).orElse("Servicio");
    }
}
