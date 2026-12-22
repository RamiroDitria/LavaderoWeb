package com.lavadero.web.lavaderos;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lavadero.web.auth.RolUsuario;
import com.lavadero.web.common.ServiceException;
import com.lavadero.web.common.TenantContext;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Configuración del propio lavadero: nombre y formulario público del QR. */
@RestController
@RequestMapping("/api/lavadero")
@RequiredArgsConstructor
public class LavaderoController {

    private final LavaderoRepository lavaderoRepository;
    private final TenantContext tenantContext;

    @GetMapping
    public LavaderoDto obtener() {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        return LavaderoDto.de(actual());
    }

    @PutMapping
    @Transactional
    public LavaderoDto guardar(@RequestBody GuardarLavaderoRequest body) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        Lavadero lavadero = actual();

        if (body.nombre() != null && !body.nombre().isBlank()) {
            lavadero.setNombre(body.nombre().trim());
        }
        if (body.slug() != null && !body.slug().isBlank()) {
            String slug = normalizarSlug(body.slug());
            if (slug.length() < 3) {
                throw ServiceException.reglaNegocio("SLUG_CORTO", "El link tiene que tener al menos 3 caracteres");
            }
            if (!slug.equals(lavadero.getSlug()) && lavaderoRepository.existsBySlug(slug)) {
                throw ServiceException.conflicto("SLUG_DUPLICADO", "Ya hay otro lavadero usando ese link");
            }
            lavadero.setSlug(slug);
        }
        if (body.qrHabilitado() != null) {
            lavadero.setQrHabilitado(body.qrHabilitado());
        }
        return LavaderoDto.de(lavaderoRepository.save(lavadero));
    }

    /** QR listo para imprimir y pegar en el mostrador: apunta al formulario público del lavadero. */
    @GetMapping(value = "/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@RequestParam(required = false) String base) {
        tenantContext.requerirRol(RolUsuario.DUENO, RolUsuario.ENCARGADO);
        Lavadero lavadero = actual();
        String url = (base == null || base.isBlank() ? "" : base.replaceAll("/+$", "")) + "/r/" + lavadero.getSlug();
        try {
            BitMatrix matriz = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 512, 512);
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"qr-" + lavadero.getSlug() + ".png\"")
                    .body(salida.toByteArray());
        } catch (WriterException | IOException e) {
            throw ServiceException.reglaNegocio("QR_NO_GENERADO", "No se pudo generar el QR: " + e.getMessage());
        }
    }

    private Lavadero actual() {
        return lavaderoRepository.findById(tenantContext.lavaderoId())
                .orElseThrow(() -> ServiceException.noEncontrado("LAVADERO_NO_ENCONTRADO", "No existe el lavadero"));
    }

    /** "Lavadero Don José" → "lavadero-don-jose". */
    static String normalizarSlug(String texto) {
        String sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return sinAcentos.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}
