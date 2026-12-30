package com.mystore.controller;

import com.mystore.service.ShopService;
import com.mystore.service.ShopService.CartView;
import com.mystore.service.ShopService.OrderView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ShopController {
    private final ShopService shop;

    public ShopController(ShopService shop) {
        this.shop = shop;
    }

    public record Quantity(@NotNull @Min(0) @Max(99) Integer quantity) {}

    // Delivery details are validated for the demo. They are not retained or shipped.
    public record Checkout(@NotBlank @Size(max=60) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Pattern(regexp="[0-9]{10}") String phone,
        @NotBlank @Size(max=500) String address,
        @NotBlank @Pattern(regexp="[0-9]{6}") String pin,
        @NotBlank @Pattern(regexp="Demo COD|Demo UPI") String payment) {}

    @GetMapping("/cart")
    public CartView cart(Principal principal) {
        return shop.getCart(principal.getName());
    }

    @PostMapping("/cart/{productId}")
    public CartView add(Principal principal, @PathVariable Long productId) {
        return shop.addToCart(principal.getName(), productId);
    }

    @PutMapping("/cart/{productId}")
    public CartView update(Principal principal, @PathVariable Long productId, @Valid @RequestBody Quantity input) {
        return shop.updateCart(principal.getName(), productId, input.quantity());
    }

    @GetMapping("/wishlist")
    public List<Long> wishlist(Principal principal) {
        return shop.getWishlist(principal.getName());
    }

    @PostMapping("/wishlist/{productId}")
    public List<Long> toggle(Principal principal, @PathVariable Long productId) {
        return shop.toggleWishlist(principal.getName(), productId);
    }

    @GetMapping("/orders")
    public List<OrderView> orders(Principal principal) {
        return shop.orderHistory(principal.getName());
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView checkout(Principal principal, @Valid @RequestBody Checkout input) {
        return shop.placeOrder(principal.getName(), input.payment());
    }
}
