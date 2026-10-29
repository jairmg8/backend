package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDateTime;

@Entity
@Table(name = "Suspension")
@Getter @Setter @NoArgsConstructor
public class Suspension {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdSuspension")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdReporte", nullable = false)
    private Reporte reporte;

    /** Se suspende a una empresa O a un usuario (nunca ambos). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdEmpresa")
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdUsuario")
    private Usuario usuario;

    @Column(name = "Motivo", nullable = false, length = 300)
    private String motivo;

    @Column(name = "FechaInicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "FechaFin")
    private LocalDateTime fechaFin;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;

    @PrePersist
    void prePersist() {
        if (fechaInicio == null) fechaInicio = Fechas.ahoraUtc();
        if (activo == null) activo = true;
    }
}
