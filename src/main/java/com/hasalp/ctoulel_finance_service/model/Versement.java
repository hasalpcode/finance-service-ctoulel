package com.hasalp.ctoulel_finance_service.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "versements")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Versement extends TenantAwareEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long versementId;

    @Column(nullable = false)
    private Long membreId;

    @Column(nullable = false)
    private Double montant;

    @Column(nullable = false)
    private String mois;

    @Column(nullable = false)
    private Integer annee;


    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime dateVersement;

}
