package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDateTime;

@Entity
@Table(name = "HistorialEstadoReporte")
@Getter @Setter @NoArgsConstructor
public class HistorialEstadoReporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdHistorial")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdReporte", nullable = false)
    private Reporte reporte;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdEstadoAnterior")
    private EstadoReporte estadoAnterior;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdEstadoNuevo", nullable = false)
    private EstadoReporte estadoNuevo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdUsuarioResponsable", nullable = false)
    private Usuario usuarioResponsable;

    @Column(name = "Comentario", length = 500)
    private String comentario;

    @Column(name = "FechaCambio", nullable = false, updatable = false)
    private LocalDateTime fechaCambio;

    @PrePersist
    void prePersist() {
        if (fechaCambio == null) fechaCambio = Fechas.ahoraUtc();
    }
}
