
package cl.duoc.pedidos360.backend;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cliente/pedidos")
public class ClientePedidoController {

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;

    public ClientePedidoController(
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository) {

        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
    }

    public record CrearPedidoRequest(
            Long productoId,
            Integer cantidad) {
    }

    public record PedidoResponse(
            Long id,
            String producto,
            Integer cantidad,
            BigDecimal total,
            String estado,
            java.time.LocalDateTime fecha) {
    }

    @GetMapping
    public ResponseEntity<?> historial(@AuthenticationPrincipal Jwt jwt) {

        Long usuarioId = Long.valueOf(jwt.getSubject());

        if (!usuarioRepository.existsById(usuarioId)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Usuario no encontrado."));
        }

        List<PedidoResponse> pedidos = pedidoRepository
                .findByUsuarioIdOrderByFechaDesc(usuarioId)
                .stream()
                .map(pedido -> new PedidoResponse(
                        pedido.getId(),
                        pedido.getProducto().getNombre(),
                        pedido.getCantidad(),
                        pedido.getTotal(),
                        pedido.getEstado(),
                        pedido.getFecha()
                ))
                .toList();

        return ResponseEntity.ok(pedidos);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> crear(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CrearPedidoRequest request) {

        if (request == null
                || request.productoId() == null
                || request.cantidad() == null
                || request.cantidad() <= 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Datos del pedido inválidos."));
        }

        Long usuarioId = Long.valueOf(jwt.getSubject());

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("mensaje", "Usuario no encontrado."));
        }

        Producto producto = productoRepository.findById(request.productoId())
                .orElse(null);

        if (producto == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Producto no encontrado."));
        }

        if (producto.getStock() < request.cantidad()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Stock insuficiente."));
        }

        BigDecimal total = producto.getPrecio()
                .multiply(BigDecimal.valueOf(request.cantidad()));

        producto.setStock(producto.getStock() - request.cantidad());

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setProducto(producto);
        pedido.setCantidad(request.cantidad());
        pedido.setTotal(total);
        pedido.setEstado("PENDIENTE");

        productoRepository.save(producto);
        Pedido guardado = pedidoRepository.save(pedido);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new PedidoResponse(
                        guardado.getId(),
                        producto.getNombre(),
                        guardado.getCantidad(),
                        guardado.getTotal(),
                        guardado.getEstado(),
                        guardado.getFecha()
                ));
    }
}
