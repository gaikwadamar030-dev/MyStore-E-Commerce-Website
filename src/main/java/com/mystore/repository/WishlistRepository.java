package com.mystore.repository;
import com.mystore.model.SavedProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<SavedProduct, Long> {
    List<SavedProduct> findByAccountIdOrderById(Long accountId);
    Optional<SavedProduct> findByAccountIdAndProductId(Long accountId, Long productId);
}
