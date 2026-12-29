package com.shopeasy.userservice.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity                       // this class = a table
@Table(name = "roles")        // table name in MySQL
@Getter @Setter               // Lombok writes getters/setters
@NoArgsConstructor @AllArgsConstructor
public class Role {

    @Id                                                   // primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // MySQL AUTO_INCREMENT
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String name;      // ROLE_USER or ROLE_ADMIN
}