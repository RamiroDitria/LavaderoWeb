package com.lavadero.web.lavaderos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lavaderos")
@Getter
@Setter
@NoArgsConstructor
public class Lavadero {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    /** Identificador público para el formulario del QR: /r/{slug}. */
    @Column(nullable = false, length = 60)
    private String slug;

    @Column(name = "qr_habilitado", nullable = false)
    private boolean qrHabilitado = true;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    /**
     * Un lavadero recién creado siempre tiene un link público usable; el dueño puede cambiarlo
     * después desde Configuración. El sufijo evita chocar con otro lavadero del mismo nombre.
     */
    @PrePersist
    void generarSlugSiFalta() {
        if (slug == null || slug.isBlank()) {
            String base = Normalizer.normalize(nombre == null ? "lavadero" : nombre.trim(), Normalizer.Form.NFD)
                    .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]+", "-")
                    .replaceAll("^-|-$", "");
            if (base.isBlank()) {
                base = "lavadero";
            }
            String sufijo = UUID.randomUUID().toString().substring(0, 6);
            slug = (base.length() > 50 ? base.substring(0, 50) : base) + "-" + sufijo;
        }
    }
}
