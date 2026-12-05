package com.ish.intake.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "declared_assets")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeclaredAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private HouseholdMember member;

    @Column(name = "asset_type", nullable = false, length = 50)
    private String assetType;

    @Column(name = "institution_name", length = 150)
    private String institutionName;

    @Column(name = "countable_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal countableValue;

    @Builder.Default
    @Column(name = "is_exempt", nullable = false)
    private boolean exempt = false;
}
