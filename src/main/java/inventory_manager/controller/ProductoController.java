package inventory_manager.controller;

import inventory_manager.model.Producto;
import inventory_manager.model.Categoria;
import inventory_manager.repository.ProductoRepository;
import inventory_manager.repository.CategoriaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @GetMapping
    public List<Producto> getAll(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Integer stockMenorQue) {

        if (categoriaId != null && stockMenorQue != null) {
            return productoRepository.findByCategoriaIdAndStockLessThan(categoriaId, stockMenorQue);
        }
        if (categoriaId != null) {
            return productoRepository.findByCategoriaId(categoriaId);
        }
        if (stockMenorQue != null) {
            return productoRepository.findByStockLessThan(stockMenorQue);
        }
        return productoRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Producto producto) {
        String error = validar(producto);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("error", error));
        }
        producto.setId(null); // POST siempre crea, nunca sobrescribe

        // Si viene un categoria.id, cargamos la categoría real de la BBDD
        if (producto.getCategoria() != null && producto.getCategoria().getId() != null) {
            Optional<Categoria> categoriaOpt = categoriaRepository.findById(producto.getCategoria().getId());
            if (categoriaOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Categoría no encontrada"));
            }
            producto.setCategoria(categoriaOpt.get());
        } else {
            producto.setCategoria(null);
        }
        Producto saved = productoRepository.save(producto);
        return ResponseEntity.status(201).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Producto datos) {
        Optional<Producto> productoOpt = productoRepository.findById(id);
        if (productoOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String error = validar(datos);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("error", error));
        }

        // Sin categoría en la petición: el producto se queda sin categoría
        Categoria categoria = null;
        if (datos.getCategoria() != null && datos.getCategoria().getId() != null) {
            categoria = categoriaRepository.findById(datos.getCategoria().getId()).orElse(null);
            if (categoria == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Categoría no encontrada"));
            }
        }

        Producto producto = productoOpt.get();
        producto.setNombre(datos.getNombre());
        producto.setDescripcion(datos.getDescripcion());
        producto.setStock(datos.getStock());
        producto.setPrecio(datos.getPrecio());
        producto.setCategoria(categoria);

        return ResponseEntity.ok(productoRepository.save(producto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!productoRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        productoRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    /** Devuelve el mensaje de error, o null si los datos son correctos. */
    private static String validar(Producto p) {
        if (p.getNombre() == null || p.getNombre().isBlank() || p.getNombre().length() > 255) {
            return "Escribe un nombre de producto (máximo 255 caracteres)";
        }
        if (p.getDescripcion() != null && p.getDescripcion().length() > 255) {
            return "La descripción no puede tener más de 255 caracteres";
        }
        if (p.getStock() == null || p.getStock() < 0) {
            return "La cantidad debe ser 0 o más";
        }
        if (p.getPrecio() == null || p.getPrecio() < 0) {
            return "El precio debe ser 0 o más";
        }
        return null;
    }
}