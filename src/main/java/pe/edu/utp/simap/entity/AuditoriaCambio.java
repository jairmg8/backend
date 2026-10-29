package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDateTime;

@Entity
@Table(name = "AuditoriaCambio")
@Getter @Setter @NoArgsConstructor
public class AuditoriaCambio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdAuditoria")
    private Long id;

    @Column(name = "NombreTabla", nullable = false, length = 100)
    private String nombreTabla;

    @Column(name = "IdRegistro", nullable = false)
    private Integer idRegistro;

    /** INSERT, UPDATE, DELETE */
    @Column(name = "Accion", nullable = false, length = 20)
    private String accion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdUsuario")
    private Usuario usuario;

    @Column(name = "Detalle", columnDefinition = "NVARCHAR(MAX)")
    private String detalle;

    @Column(name = "FechaHora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    @PrePersist
    void prePersist() {
        if (fechaHora == null) fechaHora = Fechas.ahoraUtc();
    }
}
