package inventory_manager.controller;

import inventory_manager.model.Categoria;
import inventory_manager.repository.CategoriaRepository;
import inventory_manager.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @GetMapping
    public List<Categoria> getAll() {
        return categoriaRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Categoria categoria) {
        String nombre = categoria.getNombre();
        if (nombre == null || nombre.isBlank() || nombre.length() > 255) {
            return ResponseEntity.badRequest().body(Map.of("error", "Escribe un nombre de categoría (máximo 255 caracteres)"));
        }
        categoria.setId(null); // POST siempre crea, nunca sobrescribe
        Categoria saved = categoriaRepository.save(categoria);
        return ResponseEntity.status(201).body(saved);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!categoriaRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        // Los productos no se borran: se quedan sin categoría
        productoRepository.findByCategoriaId(id).forEach(p -> p.setCategoria(null));
        categoriaRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}