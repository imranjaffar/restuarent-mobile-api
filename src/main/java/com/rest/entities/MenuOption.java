package com.rest.entities;

import jakarta.persistence.*;

@Entity
@Table(
        name = "menu_options",
        uniqueConstraints = @UniqueConstraint(columnNames = {"type", "name"})
)
public class MenuOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false)
    private String name;

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
