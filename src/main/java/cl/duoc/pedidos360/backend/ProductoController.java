
package cl.duoc.pedidos360.backend;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoRepository productoRepository;

    public ProductoController(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public List<Producto> listar() {
        return productoRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Producto producto) {

        if (producto.getNombre() == null
                || producto.getNombre().isBlank()
                || producto.getPrecio() == null
                || producto.getPrecio().signum() < 0
                || producto.getStock() == null
                || producto.getStock() < 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Datos del producto inválidos."));
        }

        producto.setId(null);

        Producto guardado = productoRepository.save(producto);

        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @RequestBody Producto datos) {

        return productoRepository.findById(id)
                .<ResponseEntity<?>>map(producto -> {

                    if (datos.getNombre() == null
                            || datos.getNombre().isBlank()
                            || datos.getPrecio() == null
                            || datos.getPrecio().signum() < 0
                            || datos.getStock() == null
                            || datos.getStock() < 0) {
                        return ResponseEntity.badRequest()
                                .body(Map.of("mensaje", "Datos del producto inválidos."));
                    }

                    producto.setNombre(datos.getNombre());
                    producto.setDescripcion(datos.getDescripcion());
                    producto.setPrecio(datos.getPrecio());
                    producto.setStock(datos.getStock());

                    return ResponseEntity.ok(productoRepository.save(producto));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Producto no encontrado.")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {

        if (!productoRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Producto no encontrado."));
        }

        productoRepository.deleteById(id);

        return ResponseEntity.ok(Map.of("mensaje", "Producto eliminado correctamente."));
    }
}
