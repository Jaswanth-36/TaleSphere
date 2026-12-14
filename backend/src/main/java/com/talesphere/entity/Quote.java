package com.talesphere.entity;

import jakarta.persistence.*;

@Entity @Table(name = "quotes")
public class Quote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 80) public String category;
}
