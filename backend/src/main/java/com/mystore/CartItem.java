package com.mystore;
import jakarta.persistence.*;
@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"customerId","productId"}))
public class CartItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 public Long id;
 public Long customerId;
 public Long productId;
 public int quantity;
}
