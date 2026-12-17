package com.campusresolve.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "staff")
public class Staff {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 80)
    private String department;
    @Column(length = 160)
    private String email;
    protected Staff() { }
    public Staff(String name, String department, String email) {
        this.name = name;
        this.department = department;
        this.email = email;
    }
    public String getEmail() { return email; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
}
