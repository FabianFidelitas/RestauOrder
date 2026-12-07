package com.restauorder.domain;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
public class Permiso {
    @Id
    @Column(length = 40)
    private String codigo;
}
