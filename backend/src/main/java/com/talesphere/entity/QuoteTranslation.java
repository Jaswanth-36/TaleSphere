package com.talesphere.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "quote_translations", uniqueConstraints = @UniqueConstraint(columnNames = {"quote_id", "lang"}))
public class QuoteTranslation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "quote_id") public Quote quote;
    @Column(nullable = false, length = 5) public String lang;
    @Column(nullable = false, length = 600) public String quoteText;
    @Column(length = 150) public String attribution = "Original (TaleSphere)";
    @Column(nullable = false, length = 12) public String status = "DRAFT";
}
