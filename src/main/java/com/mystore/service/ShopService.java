package com.mystore.service;

import com.mystore.model.*;
import com.mystore.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class ShopService {
    private final AccountRepository accounts;
    private final ProductRepository products;
    private final CartRepository carts;
    private final WishlistRepository saved;
    private final PurchaseRepository purchases;

    public ShopService(AccountRepository accounts, ProductRepository products,
                       CartRepository carts, WishlistRepository saved, PurchaseRepository purchases) {
        this.accounts = accounts;
        this.products = products;
        this.carts = carts;
        this.saved = saved;
        this.purchases = purchases;
    }

    // Response types keep database implementation details out of the frontend.
    public record CartLine(Long id, String name, int price, int quantity, String image, int stock, boolean active) {}
    public record CartView(List<CartLine> items, long total) {}
    public record OrderView(Long id, Instant date, long total, String payment, List<OrderLine> items) {}

    private Account account(String email) {
        return accounts.findByEmail(email).orElseThrow();
    }

    private Account lockedAccount(String email) {
        return accounts.lockByEmail(email).orElseThrow();
    }

    private Product product(Long id) {
        return products.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void checkStock(Product product, int quantity) {
        if (!product.active || product.stock < quantity) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Product unavailable or insufficient stock");
        }
    }

    public CartView getCart(String email) {
        return cartView(account(email).id);
    }

    private CartView cartView(Long accountId) {
        List<CartLine> items = new ArrayList<>();
        long total = 0;
        for (CartItem item : carts.findByAccountIdOrderById(accountId)) {
            Product product = product(item.productId);
            items.add(new CartLine(product.id, product.name, product.price, item.quantity, product.image, product.stock, product.active));
            total += (long) product.price * item.quantity;
        }
        return new CartView(items, total);
    }

    @Transactional
    public CartView addToCart(String email, Long productId) {
        Account account = lockedAccount(email);
        Product product = product(productId);
        CartItem item = carts.findByAccountIdAndProductId(account.id, productId).orElse(new CartItem());
        item.accountId = account.id;
        item.productId = productId;
        if (item.quantity >= 99) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum 99 items");
        checkStock(product, item.quantity + 1);
        item.quantity++;
        carts.save(item);
        return cartView(account.id);
    }

    @Transactional
    public CartView updateCart(String email, Long productId, int quantity) {
        Account account = lockedAccount(email);
        Product product = product(productId);
        CartItem item = carts.findByAccountIdAndProductId(account.id, productId).orElse(new CartItem());
        if (quantity == 0) {
            if (item.id != null) carts.delete(item);
        } else {
            checkStock(product, quantity);
            item.accountId = account.id;
            item.productId = productId;
            item.quantity = quantity;
            carts.save(item);
        }
        return cartView(account.id);
    }

    public List<Long> getWishlist(String email) {
        List<Long> ids = new ArrayList<>();
        for (SavedProduct item : saved.findByAccountIdOrderById(account(email).id)) {
            if (product(item.productId).active) ids.add(item.productId);
        }
        return ids;
    }

    @Transactional
    public List<Long> toggleWishlist(String email, Long productId) {
        Account account = lockedAccount(email);
        product(productId);
        SavedProduct existing = saved.findByAccountIdAndProductId(account.id, productId).orElse(null);
        if (existing != null) {
            saved.delete(existing);
        } else {
            if (!product(productId).active) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            SavedProduct item = new SavedProduct();
            item.accountId = account.id;
            item.productId = productId;
            saved.save(item);
        }
        return getWishlist(email);
    }

    @Transactional
    public OrderView placeOrder(String email, String payment) {
        Account account = lockedAccount(email);
        List<CartItem> items = carts.findByAccountIdOrderById(account.id);
        if (items.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        Purchase order = new Purchase();
        order.accountId = account.id;
        order.date = Instant.now();
        order.payment = payment;
        // Lock stock rows in a consistent order to prevent overselling.
        items.sort(java.util.Comparator.comparing(item -> item.productId));
        for (CartItem item : items) {
            Product product = products.lockById(item.productId).orElseThrow();
            checkStock(product, item.quantity);
            product.stock -= item.quantity;
            products.save(product);
            OrderLine line = new OrderLine();
            line.productId = product.id;
            line.name = product.name;
            line.price = product.price;
            line.quantity = item.quantity;
            order.items.add(line);
            // Always calculate prices from the database, never from browser totals.
            order.total += (long) line.price * line.quantity;
        }
        Purchase savedOrder = purchases.save(order);
        carts.deleteAll(items);
        return orderView(savedOrder);
    }

    public List<OrderView> orderHistory(String email) {
        List<OrderView> result = new ArrayList<>();
        for (Purchase order : purchases.findByAccountIdOrderByIdDesc(account(email).id)) {
            result.add(orderView(order));
        }
        return result;
    }

    private OrderView orderView(Purchase order) {
        return new OrderView(order.id, order.date, order.total, order.payment, order.items);
    }
}
