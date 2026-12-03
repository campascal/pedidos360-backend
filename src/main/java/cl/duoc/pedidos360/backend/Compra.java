package cl.duoc.pedidos360.backend;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
@Table(name = "compras_cliente")
public class Compra {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;
    @Column(nullable = false, length = 30)
    private String estado = "PENDIENTE";
    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;
    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleCompra> detalles = new ArrayList<>();
    @PrePersist public void prePersist() { if (fecha == null) fecha = LocalDateTime.now(); }
    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getEstado() { return estado; }
    public LocalDateTime getFecha() { return fecha; }
    public List<DetalleCompra> getDetalles() { return detalles; }
    public void agregarDetalle(DetalleCompra detalle) { detalle.setCompra(this); detalles.add(detalle); }
}
