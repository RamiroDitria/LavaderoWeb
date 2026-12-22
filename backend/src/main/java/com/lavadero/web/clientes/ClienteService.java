package com.lavadero.web.clientes;

import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final TenantContext tenantContext;

    @Transactional
    public Cliente crear(String nombre, String apellido, String telefono, String email) {
        if (nombre == null || nombre.isBlank()) {
            throw ServiceException.reglaNegocio("CLIENTE_SIN_NOMBRE", "El cliente necesita un nombre");
        }
        if (telefono == null || telefono.isBlank()) {
            throw ServiceException.reglaNegocio("CLIENTE_SIN_TELEFONO", "El cliente necesita un teléfono");
        }
        Cliente cliente = new Cliente();
        cliente.setLavaderoId(tenantContext.lavaderoId());
        cliente.setNombre(nombre.trim());
        cliente.setApellido(apellido == null || apellido.isBlank() ? null : apellido.trim());
        cliente.setTelefono(normalizarTelefono(telefono));
        cliente.setEmail(email == null || email.isBlank() ? null : email.trim());
        return clienteRepository.save(cliente);
    }

    /**
     * Un cliente puede tener más de un vehículo: si ya hay un cliente con ese teléfono se le
     * asigna el vehículo nuevo en vez de duplicarlo.
     */
    public Optional<Cliente> buscarPorTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) {
            return Optional.empty();
        }
        return clienteRepository.findFirstByLavaderoIdAndTelefonoOrderByIdAsc(
                tenantContext.lavaderoId(), normalizarTelefono(telefono));
    }

    public Cliente obtener(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> ServiceException.noEncontrado("CLIENTE_NO_ENCONTRADO", "No existe el cliente " + id));
        if (!cliente.getLavaderoId().equals(tenantContext.lavaderoId())) {
            throw ServiceException.noEncontrado("CLIENTE_NO_ENCONTRADO", "No existe el cliente " + id);
        }
        return cliente;
    }

    public static String normalizarTelefono(String telefono) {
        return telefono == null ? null : telefono.trim().replaceAll("[\\s()-]", "");
    }
}
