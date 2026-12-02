package br.com.elderconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Catalogo criado pela migration V3 (categorias fixas do frontend). */
@Entity
@Table(name = "categories")
public class Category {
    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    protected Category() {}

    public String getId() { return id; }
    public String getName() { return name; }
}
