package cl.duoc.pedidos360.backend;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cliente/pedidos")
public class ClientePedidoController {
    private final CompraRepository compras;
    private final UsuarioRepository usuarios;
    private final ProductoRepository productos;

    public ClientePedidoController(CompraRepository compras, UsuarioRepository usuarios,
            ProductoRepository productos) {
        this.compras = compras;
        this.usuarios = usuarios;
        this.productos = productos;
    }

    public record ItemRequest(Long productoId, Integer cantidad) {}
    public record CrearPedidoRequest(Long productoId, Integer cantidad, List<ItemRequest> items) {}
    public record ItemResponse(Long productoId, String producto, Integer cantidad,
                               BigDecimal precioUnitario, BigDecimal subtotal) {}
    public record CompraResponse(Long id, String cliente, List<ItemResponse> items,
                                 BigDecimal total, String estado, java.time.LocalDateTime fecha) {}

    private CompraResponse respuesta(Compra compra) {
        List<ItemResponse> items = compra.getDetalles().stream()
            .map(d -> new ItemResponse(d.getProducto().getId(), d.getProducto().getNombre(),
                    d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal())).toList();
        return new CompraResponse(compra.getId(), compra.getUsuario().getNombre(), items,
                compra.getTotal(), compra.getEstado(), compra.getFecha());
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> historial(@AuthenticationPrincipal Jwt jwt) {
        Long usuarioId = Long.valueOf(jwt.getSubject());
        if (!usuarios.existsById(usuarioId))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensaje", "Usuario no encontrado."));
        return ResponseEntity.ok(compras.findByUsuarioIdOrderByFechaDesc(usuarioId).stream()
                .map(this::respuesta).toList());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> crear(@AuthenticationPrincipal Jwt jwt, @RequestBody CrearPedidoRequest request) {
        if (request == null)
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Pedido vacío."));
        List<ItemRequest> items = request.items();
        if (items == null || items.isEmpty()) {
            items = java.util.Collections.singletonList(new ItemRequest(request.productoId(), request.cantidad()));
        }
        if (items.isEmpty() || items.size() > 100)
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Cantidad de productos inválida."));
        var ids = new HashSet<Long>();
        for (ItemRequest item : items) {
            if (item == null || item.productoId() == null || item.cantidad() == null
                    || item.cantidad() <= 0 || !ids.add(item.productoId()))
                return ResponseEntity.badRequest().body(Map.of("mensaje", "Productos o cantidades inválidas o duplicadas."));
        }
        Usuario usuario = usuarios.findById(Long.valueOf(jwt.getSubject())).orElse(null);
        if (usuario == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensaje", "Usuario no encontrado."));
        Compra compra = new Compra();
        compra.setUsuario(usuario);
        BigDecimal total = BigDecimal.ZERO;
        for (ItemRequest item : items) {
            Producto producto = productos.findById(item.productoId()).orElse(null);
            if (producto == null)
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Producto ID " + item.productoId() + " no existe en MySQL local. Verifica que coincida con el catálogo de AWS."));
            if (producto.getStock() == null || producto.getStock() < item.cantidad())
                return ResponseEntity.badRequest().body(Map.of("mensaje", "Stock insuficiente para " + producto.getNombre()));
            BigDecimal subtotal = producto.getPrecio().multiply(BigDecimal.valueOf(item.cantidad()));
            DetalleCompra detalle = new DetalleCompra();
            detalle.setProducto(producto);
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setSubtotal(subtotal);
            compra.agregarDetalle(detalle);
            total = total.add(subtotal);
        }
        compra.setTotal(total);
        for (DetalleCompra detalle : compra.getDetalles()) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() - detalle.getCantidad());
            productos.save(producto);
        }
        Compra guardada = compras.saveAndFlush(compra);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta(guardada));
    }
}
