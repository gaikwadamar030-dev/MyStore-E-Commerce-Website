package com.mystore;
import jakarta.persistence.*;
@Entity
@Table(uniqueConstraints=@UniqueConstraint(columnNames={"customerId","productId"}))
public class WishlistItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 public Long id;
 @Column(nullable=false) public Long customerId;
 @Column(nullable=false) public Long productId;
}
