package inventory_manager.repository;

import inventory_manager.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaId(Long categoriaId);
    List<Producto> findByCategoriaIdAndStockLessThan(Long categoriaId, Integer cantidad);
    List<Producto> findByStockLessThan(Integer cantidad);
}