package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "pagos")
public class Pago implements EntityInterface {

    @Expose
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Relación HACIA ARRIBA (Con @Expose y EAGER)
    @Expose
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cuota_id", nullable = false)
    private Cuota cuota;

    @Expose
    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Expose
    @Column(name = "forma_pago", nullable = false)
    private String formaPago; // Luego puedes migrarlo a un Enum (EFECTIVO, TRANSFERENCIA, MERCADO_PAGO)

    @Expose
    @Column(name = "importe", precision = 10, scale = 2, nullable = false)
    private BigDecimal importe;

    public Pago() {
    }

    public Pago(Cuota cuota, LocalDate fecha, String formaPago, BigDecimal importe) {
        this.cuota = cuota;
        this.fecha = fecha;
        this.formaPago = formaPago;
        this.importe = importe;
    }

    // ==========================================
    // IGUALDAD (Sin clave natural única, se compara por ID generado)
    // ==========================================
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pago)) return false;
        Pago pago = (Pago) o;
        return this.id != null && Objects.equals(this.id, pago.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================
    @Override
    public Integer getId() { return id; }

    @Override
    public void setId(Integer id) { this.id = id; }

    public Cuota getCuota() { return cuota; }
    public void setCuota(Cuota cuota) { this.cuota = cuota; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public String getFormaPago() { return formaPago; }
    public void setFormaPago(String formaPago) { this.formaPago = formaPago; }

    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }
}


