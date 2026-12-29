package com.mystore;
import jakarta.persistence.*;
@Entity
public class Customer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 public Long id;
 public String name;
 @Column(nullable=false,unique=true)
 public String email;
 @Column(nullable=false)
 public String passwordHash;
}
