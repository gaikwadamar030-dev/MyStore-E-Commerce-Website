package com.mystore.repository;
import com.mystore.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByAccountIdOrderById(Long accountId);
    Optional<CartItem> findByAccountIdAndProductId(Long accountId, Long productId);
}
