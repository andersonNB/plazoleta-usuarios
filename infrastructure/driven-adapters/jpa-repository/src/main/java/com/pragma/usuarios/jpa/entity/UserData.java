package com.pragma.usuarios.jpa.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String apellido;
    @Column(name = "numero_documento", unique = true)
    private String documento;
    private String celular;
    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;
    @Column(unique = true)
    private String correo;
    private String clave;
    @ManyToOne
    @JoinColumn(name = "id_rol")
    private RoleData rol;

}