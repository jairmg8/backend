package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDateTime;

@Entity
@Table(name = "EvidenciaReporte")
@Getter @Setter @NoArgsConstructor
public class EvidenciaReporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEvidencia")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdReporte", nullable = false)
    private Reporte reporte;

    /** FOTO, VIDEO */
    @Column(name = "TipoArchivo", nullable = false, length = 10)
    private String tipoArchivo;

    /** Ruta relativa dentro de simap.storage.ruta */
    @Column(name = "RutaArchivo", nullable = false, length = 400)
    private String rutaArchivo;

    @Column(name = "FechaCarga", nullable = false, updatable = false)
    private LocalDateTime fechaCarga;

    @PrePersist
    void prePersist() {
        if (fechaCarga == null) fechaCarga = Fechas.ahoraUtc();
    }
}
