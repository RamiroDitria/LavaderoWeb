package com.lavadero.web.ordenes;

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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Flujo de una orden de trabajo, recortado del escritorio para este paso (sin WhatsApp,
 * sugerencias, historial ni ingreso por QR — eso llega en pasos posteriores del PLAN.md):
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

    private OrdenLavado obtenerEntidad(Long id) {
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
                .map(item -> new ServicioAplicadoDto(nombreServicio(item.getServicioId()), item.getPrecioAplicado()))
                .toList();
        return new OrdenDto(orden.getId(), vehiculo.getPatente(), vehiculo.getTipo(), cliente.getNombreCompleto(),
                orden.getEstado(), orden.getFechaIngreso(), servicios, orden.total());
    }

    private String nombreServicio(Long servicioId) {
        return servicioRepository.findById(servicioId).map(Servicio::getNombre).orElse("Servicio");
    }
}
