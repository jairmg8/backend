package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.security.CifradoConverter;
import pe.edu.utp.simap.util.Fechas;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Reporte")
@Getter @Setter @NoArgsConstructor
public class Reporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdReporte")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdTipoReporte", nullable = false)
    private TipoReporte tipo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdZona", nullable = false)
    private Zona zona;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdEquipo")
    private EquipoEstructura equipo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdEmpresaInvolucrada")
    private Empresa empresaInvolucrada;

    /** NULL cuando el reporte es anonimo (RNF01). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdUsuarioReporta")
    private Usuario usuarioReporta;

    @Column(name = "EsAnonimo", nullable = false)
    private Boolean esAnonimo = false;

    @Column(name = "Descripcion", nullable = false, length = 1000)
    private String descripcion;

    @Column(name = "Latitud", precision = 9, scale = 6)
    private BigDecimal latitud;

    @Column(name = "Longitud", precision = 9, scale = 6)
    private BigDecimal longitud;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdEstadoActual", nullable = false)
    private EstadoReporte estadoActual;

    /** Codigo publico para que el reportante (incluso anonimo) consulte el avance. Ver database/02_ajustes.sql */
    @Column(name = "CodigoSeguimiento", length = 20)
    private String codigoSeguimiento;

    /* ---- Datos opcionales del reportante (ver database/04_dni_consentimiento.sql) ---- */

    /** DNI cifrado con AES-256-GCM en la BD. Solo se guarda si el reportante acepta la politica de datos. */
    @Convert(converter = CifradoConverter.class)
    @Column(name = "DniReportante", length = 200)
    private String dniReportante;

    @Column(name = "AceptaPolitica", nullable = false)
    private Boolean aceptaPolitica = false;

    @Column(name = "FechaAceptaPolitica")
    private LocalDateTime fechaAceptaPolitica;

    @Column(name = "VersionPolitica", length = 20)
    private String versionPolitica;

    /** PENDIENTE, VALIDADO, RECHAZADO (null si no dejo DNI) */
    @Column(name = "EstadoDni", length = 20)
    private String estadoDni;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdUsuarioValidaDni")
    private Usuario usuarioValidaDni;

    @Column(name = "FechaValidacionDni")
    private LocalDateTime fechaValidacionDni;

    @Column(name = "ObservacionDni", length = 300)
    private String observacionDni;

    @Column(name = "FechaReporte", nullable = false, updatable = false)
    private LocalDateTime fechaReporte;

    @Column(name = "FechaCierre")
    private LocalDateTime fechaCierre;

    @OneToMany(mappedBy = "reporte", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fechaCarga ASC")
    private List<EvidenciaReporte> evidencias = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (fechaReporte == null) fechaReporte = Fechas.ahoraUtc();
        if (esAnonimo == null) esAnonimo = false;
        if (aceptaPolitica == null) aceptaPolitica = false;
    }
}
