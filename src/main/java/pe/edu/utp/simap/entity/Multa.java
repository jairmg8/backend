package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Multa")
@Getter @Setter @NoArgsConstructor
public class Multa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdMulta")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdReporte", nullable = false)
    private Reporte reporte;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdEmpresa", nullable = false)
    private Empresa empresa;

    @Column(name = "Monto", nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "Motivo", nullable = false, length = 300)
    private String motivo;

    /** PENDIENTE, PAGADA, ANULADA */
    @Column(name = "Estado", nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(name = "FechaEmision", nullable = false, updatable = false)
    private LocalDateTime fechaEmision;

    @PrePersist
    void prePersist() {
        if (fechaEmision == null) fechaEmision = Fechas.ahoraUtc();
        if (estado == null) estado = "PENDIENTE";
    }
}
