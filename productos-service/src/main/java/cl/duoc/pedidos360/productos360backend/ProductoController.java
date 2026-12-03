
package cl.duoc.pedidos360.productos360backend;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoRepository repository;

    public ProductoController(ProductoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Producto> listar() {
        return repository.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crear(@RequestBody Producto producto) {
        validar(producto);
        producto.setId(null);
        producto.setNombre(producto.getNombre().trim());
        producto.setCategoria(producto.getCategoria().trim());
        return repository.save(producto);
    }

    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Long id, @RequestBody Producto datos) {
        validar(datos);

        Producto producto = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Producto no encontrado"));

        producto.setNombre(datos.getNombre().trim());
        producto.setPrecio(datos.getPrecio());
        producto.setCategoria(datos.getCategoria().trim());
        producto.setDescripcion(datos.getDescripcion());
        producto.setImagen(datos.getImagen());

        return repository.save(producto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Producto no encontrado");
        }
        repository.deleteById(id);
    }

    private void validar(Producto producto) {
        if (producto == null
            || producto.getNombre() == null
            || producto.getNombre().isBlank()
            || producto.getCategoria() == null
            || producto.getCategoria().isBlank()
            || producto.getPrecio() == null
            || producto.getPrecio() <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Nombre, categoria y precio valido son obligatorios");
        }
    }
}
