package com.lavadero.web.importador;

import com.lavadero.web.clientes.Cliente;
import com.lavadero.web.clientes.ClienteRepository;
import com.lavadero.web.clientes.ClienteService;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.ordenes.EstadoOrdenLavado;
import com.lavadero.web.ordenes.MedioPago;
import com.lavadero.web.ordenes.OrdenLavado;
import com.lavadero.web.ordenes.OrdenLavadoRepository;
import com.lavadero.web.ordenes.OrdenLavadoServicio;
import com.lavadero.web.ordenes.OrigenOrden;
import com.lavadero.web.servicios.Servicio;
import com.lavadero.web.servicios.ServicioRepository;
import com.lavadero.web.vehiculos.TipoVehiculo;
import com.lavadero.web.vehiculos.Vehiculo;
import com.lavadero.web.vehiculos.VehiculoRepository;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Importa los datos de la app de escritorio (base H2 de {@code Lavadero-de-autos}) al lavadero
 * indicado. Se corre una sola vez, cuando un lavadero que ya venía usando el escritorio pasa a la
 * web.
 *
 * <p>Qué se trae: clientes, vehículos, servicios con sus precios, y el historial de órdenes con
 * los servicios aplicados. Qué NO: usuarios (las contraseñas del escritorio no sirven acá y los
 * roles cambiaron), notificaciones y sugerencias viejas (son operativas, no historial), y la
 * sincronización con Google Sheets (reemplazada por el QR propio).
 *
 * <p>Es idempotente por clave natural: si ya existe un cliente con ese teléfono, un vehículo con
 * esa patente o un servicio con ese nombre, se reutiliza en vez de duplicar. Correrlo dos veces no
 * duplica datos, pero sí vuelve a traer órdenes (que no tienen clave natural): por eso el modo
 * simulación.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImportadorService {

    private final ClienteRepository clienteRepository;
    private final VehiculoRepository vehiculoRepository;
    private final ServicioRepository servicioRepository;
    private final OrdenLavadoRepository ordenRepository;

    /**
     * @param rutaBase ruta al archivo .mv.db del escritorio, SIN la extensión
     *                 (ej. {@code /Users/x/GestorLavadero/data/lavadero})
     * @param simulacion si es true no escribe nada: solo cuenta qué entraría
     */
    @Transactional
    public ResultadoImportacion importar(Long lavaderoId, String rutaBase, boolean simulacion) {
        validarRuta(rutaBase);
        List<String> avisos = new ArrayList<>();

        try (Connection conexion = DriverManager.getConnection(
                "jdbc:h2:file:" + rutaBase + ";ACCESS_MODE_DATA=r;AUTO_SERVER=FALSE", "sa", "")) {

            Map<Long, Long> clientes = importarClientes(conexion, lavaderoId, simulacion, avisos);
            Map<Long, Long> vehiculos = importarVehiculos(conexion, lavaderoId, clientes, simulacion, avisos);
            Map<Long, Long> servicios = importarServicios(conexion, lavaderoId, simulacion, avisos);
            int ordenes = importarOrdenes(conexion, lavaderoId, vehiculos, servicios, simulacion, avisos);

            return new ResultadoImportacion(simulacion, clientes.size(), vehiculos.size(), servicios.size(), ordenes,
                    avisos);
        } catch (SQLException e) {
            throw ServiceException.reglaNegocio("IMPORTACION_FALLIDA",
                    "No se pudo leer la base del escritorio: " + e.getMessage());
        }
    }

    private void validarRuta(String rutaBase) {
        if (rutaBase == null || rutaBase.isBlank()) {
            throw ServiceException.reglaNegocio("RUTA_VACIA", "Indicá dónde está la base del escritorio");
        }
        if (rutaBase.endsWith(".mv.db")) {
            throw ServiceException.reglaNegocio("RUTA_CON_EXTENSION",
                    "Poné la ruta sin el \".mv.db\" final (H2 la agrega sola)");
        }
        if (!Files.exists(Path.of(rutaBase + ".mv.db"))) {
            throw ServiceException.noEncontrado("BASE_NO_ENCONTRADA",
                    "No existe el archivo " + rutaBase + ".mv.db");
        }
    }

    /** @return viejo id de escritorio → nuevo id en la web */
    private Map<Long, Long> importarClientes(Connection conexion, Long lavaderoId, boolean simulacion,
                                             List<String> avisos) throws SQLException {
        Map<Long, Long> mapa = new HashMap<>();
        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre, apellido, telefono, email FROM clientes")) {
            while (rs.next()) {
                long idViejo = rs.getLong("id");
                String telefono = ClienteService.normalizarTelefono(rs.getString("telefono"));

                Cliente existente = clienteRepository
                        .findFirstByLavaderoIdAndTelefonoOrderByIdAsc(lavaderoId, telefono)
                        .orElse(null);
                if (existente != null) {
                    mapa.put(idViejo, existente.getId());
                    continue;
                }
                if (simulacion) {
                    mapa.put(idViejo, -idViejo);
                    continue;
                }
                Cliente cliente = new Cliente();
                cliente.setLavaderoId(lavaderoId);
                cliente.setNombre(rs.getString("nombre"));
                cliente.setApellido(rs.getString("apellido"));
                cliente.setTelefono(telefono);
                cliente.setEmail(rs.getString("email"));
                mapa.put(idViejo, clienteRepository.save(cliente).getId());
            }
        }
        return mapa;
    }

    private Map<Long, Long> importarVehiculos(Connection conexion, Long lavaderoId, Map<Long, Long> clientes,
                                              boolean simulacion, List<String> avisos) throws SQLException {
        Map<Long, Long> mapa = new HashMap<>();
        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, patente, tipo, cliente_id FROM vehiculos")) {
            while (rs.next()) {
                long idViejo = rs.getLong("id");
                String patente = rs.getString("patente").trim().toUpperCase().replaceAll("[\\s-]", "");
                Long clienteNuevo = clientes.get(rs.getLong("cliente_id"));
                if (clienteNuevo == null) {
                    avisos.add("Vehículo " + patente + ": no se encontró su cliente, se salteó");
                    continue;
                }

                Vehiculo existente = vehiculoRepository.findByLavaderoIdAndPatente(lavaderoId, patente).orElse(null);
                if (existente != null) {
                    mapa.put(idViejo, existente.getId());
                    continue;
                }
                if (simulacion) {
                    mapa.put(idViejo, -idViejo);
                    continue;
                }
                Vehiculo vehiculo = new Vehiculo();
                vehiculo.setLavaderoId(lavaderoId);
                vehiculo.setPatente(patente);
                vehiculo.setTipo(TipoVehiculo.valueOf(rs.getString("tipo")));
                vehiculo.setClienteId(clienteNuevo);
                mapa.put(idViejo, vehiculoRepository.save(vehiculo).getId());
            }
        }
        return mapa;
    }

    private Map<Long, Long> importarServicios(Connection conexion, Long lavaderoId, boolean simulacion,
                                              List<String> avisos) throws SQLException {
        Map<Long, Long> mapa = new HashMap<>();
        Map<Long, Map<TipoVehiculo, BigDecimal>> precios = leerPrecios(conexion);

        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nombre, activo FROM servicios")) {
            while (rs.next()) {
                long idViejo = rs.getLong("id");
                String nombre = rs.getString("nombre").trim();

                if (servicioRepository.existsByLavaderoIdAndNombre(lavaderoId, nombre)) {
                    servicioRepository.findByLavaderoIdOrderByIdAsc(lavaderoId).stream()
                            .filter(s -> s.getNombre().equals(nombre))
                            .findFirst()
                            .ifPresent(s -> mapa.put(idViejo, s.getId()));
                    avisos.add("Servicio \"" + nombre + "\" ya existía: se reutilizó el de la web");
                    continue;
                }
                if (simulacion) {
                    mapa.put(idViejo, -idViejo);
                    continue;
                }
                Servicio servicio = new Servicio();
                servicio.setLavaderoId(lavaderoId);
                servicio.setNombre(nombre);
                servicio.setActivo(rs.getBoolean("activo"));
                servicio.getPrecios().putAll(precios.getOrDefault(idViejo, Map.of()));
                mapa.put(idViejo, servicioRepository.save(servicio).getId());
            }
        }
        return mapa;
    }

    private Map<Long, Map<TipoVehiculo, BigDecimal>> leerPrecios(Connection conexion) throws SQLException {
        Map<Long, Map<TipoVehiculo, BigDecimal>> precios = new HashMap<>();
        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT servicio_id, tipo_vehiculo, precio FROM servicio_precios")) {
            while (rs.next()) {
                precios.computeIfAbsent(rs.getLong("servicio_id"), id -> new HashMap<>())
                        .put(TipoVehiculo.valueOf(rs.getString("tipo_vehiculo")), rs.getBigDecimal("precio"));
            }
        }
        return precios;
    }

    private int importarOrdenes(Connection conexion, Long lavaderoId, Map<Long, Long> vehiculos,
                                Map<Long, Long> servicios, boolean simulacion, List<String> avisos)
            throws SQLException {
        Map<Long, List<ItemViejo>> items = leerItems(conexion);
        int importadas = 0;

        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("""
                     SELECT id, vehiculo_id, estado, origen, fecha_ingreso, fecha_inicio, fecha_listo,
                            fecha_cobro, medio_pago, operador_registro, encargado_cobro
                     FROM ordenes_lavado ORDER BY id""")) {
            while (rs.next()) {
                long idViejo = rs.getLong("id");
                Long vehiculoNuevo = vehiculos.get(rs.getLong("vehiculo_id"));
                if (vehiculoNuevo == null) {
                    avisos.add("Orden " + idViejo + ": no se encontró su vehículo, se salteó");
                    continue;
                }
                importadas++;
                if (simulacion) {
                    continue;
                }

                OrdenLavado orden = new OrdenLavado();
                orden.setLavaderoId(lavaderoId);
                orden.setVehiculoId(vehiculoNuevo);
                orden.setEstado(EstadoOrdenLavado.valueOf(rs.getString("estado")));
                orden.setOrigen(leerOrigen(rs.getString("origen")));
                orden.setFechaIngreso(aFecha(rs.getTimestamp("fecha_ingreso")));
                orden.setFechaInicio(aFecha(rs.getTimestamp("fecha_inicio")));
                orden.setFechaListo(aFecha(rs.getTimestamp("fecha_listo")));
                orden.setFechaCobro(aFecha(rs.getTimestamp("fecha_cobro")));
                String medioPago = rs.getString("medio_pago");
                orden.setMedioPago(medioPago == null ? null : MedioPago.valueOf(medioPago));
                orden.setOperadorRegistro(rs.getString("operador_registro"));
                orden.setEncargadoCobro(rs.getString("encargado_cobro"));

                for (ItemViejo item : items.getOrDefault(idViejo, List.of())) {
                    Long servicioNuevo = servicios.get(item.servicioId());
                    if (servicioNuevo == null) {
                        avisos.add("Orden " + idViejo + ": un servicio no se pudo mapear, se salteó ese ítem");
                        continue;
                    }
                    OrdenLavadoServicio nuevo = new OrdenLavadoServicio();
                    nuevo.setServicioId(servicioNuevo);
                    nuevo.setPrecioAplicado(item.precio());
                    orden.agregarServicio(nuevo);
                }
                ordenRepository.save(orden);
            }
        }
        return importadas;
    }

    private Map<Long, List<ItemViejo>> leerItems(Connection conexion) throws SQLException {
        Map<Long, List<ItemViejo>> items = new HashMap<>();
        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT orden_id, servicio_id, precio_aplicado FROM orden_lavado_servicios")) {
            while (rs.next()) {
                items.computeIfAbsent(rs.getLong("orden_id"), id -> new ArrayList<>())
                        .add(new ItemViejo(rs.getLong("servicio_id"), rs.getBigDecimal("precio_aplicado")));
            }
        }
        return items;
    }

    /** El escritorio tenía origen MANUAL/QR (Google Sheets); acá QR es el formulario propio. */
    private OrigenOrden leerOrigen(String origen) {
        try {
            return origen == null ? OrigenOrden.MANUAL : OrigenOrden.valueOf(origen);
        } catch (IllegalArgumentException e) {
            return OrigenOrden.MANUAL;
        }
    }

    private java.time.LocalDateTime aFecha(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private record ItemViejo(Long servicioId, BigDecimal precio) {
    }
}
