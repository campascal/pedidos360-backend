package cl.duoc.pedidos360.backend;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {
    List<Compra> findByUsuarioIdOrderByFechaDesc(Long usuarioId);
    List<Compra> findAllByOrderByFechaDesc();
}
