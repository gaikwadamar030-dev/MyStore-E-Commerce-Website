package com.mystore;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.List;
@RestController
@RequestMapping("/api/products")
public class ProductController {
 private final ProductRepository repository;
 public ProductController(ProductRepository repository) {
  this.repository = repository;
 }
 @GetMapping
 public List<Product> products(@RequestParam(defaultValue="") String search) {
  return repository.findByNameContainingIgnoreCase(search);
 }
 @GetMapping("/{id}")
 public ResponseEntity<Product> product(@PathVariable Long id) {
  return repository.findById(id).map(ResponseEntity::ok)
   .orElseGet(() -> ResponseEntity.notFound().build());
 }
}
