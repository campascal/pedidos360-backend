package cl.duoc.pedidos360.backend;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/pedidos")
public class AdminPedidosController {
    private final CompraRepository compras;
    public AdminPedidosController(CompraRepository compras) { this.compras = compras; }
    public record Item(Long productoId, String producto, Integer cantidad,
                       java.math.BigDecimal precioUnitario, java.math.BigDecimal subtotal) {}
    public record Resultado(Long id, String cliente, String correo, List<Item> items,
                            java.math.BigDecimal total, String estado, java.time.LocalDateTime fecha) {}
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Resultado>> listar() {
        return ResponseEntity.ok(compras.findAllByOrderByFechaDesc().stream().map(compra ->
            new Resultado(compra.getId(), compra.getUsuario().getNombre(), compra.getUsuario().getCorreo(),
                compra.getDetalles().stream().map(d -> new Item(d.getProducto().getId(),
                    d.getProducto().getNombre(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal())).toList(),
                compra.getTotal(), compra.getEstado(), compra.getFecha())).toList());
    }
}
