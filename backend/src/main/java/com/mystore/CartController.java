package com.mystore;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@RestController
@RequestMapping("/api/cart")
public class CartController {
 private final CartRepository cart;
 private final ProductRepository products;
 public CartController(CartRepository cart,ProductRepository products){this.cart=cart;this.products=products;}
 private Long customer(HttpServletRequest request){
  var session=request.getSession(false);
  if(session==null || !(session.getAttribute("customerId") instanceof Long id)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  return id;
 }
 @GetMapping
 public List<CartItem> list(HttpServletRequest request){return cart.findByCustomerId(customer(request));}
 public record Item(Long productId,int quantity){}
 @PutMapping
 @Transactional
 public CartItem save(@RequestBody Item input,HttpServletRequest request){
  Long id=customer(request);
  if(input.productId()==null || input.quantity()<1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  Product product=products.findById(input.productId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  if(input.quantity()>product.stock) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Insufficient stock");
  CartItem item=cart.findByCustomerIdAndProductId(id,product.id).orElseGet(CartItem::new);
  item.customerId=id;item.productId=product.id;item.quantity=input.quantity();
  return cart.save(item);
 }
 @DeleteMapping("/{productId}")
 @Transactional
 public void remove(@PathVariable Long productId,HttpServletRequest request){
  cart.findByCustomerIdAndProductId(customer(request),productId).ifPresent(cart::delete);
 }
}
