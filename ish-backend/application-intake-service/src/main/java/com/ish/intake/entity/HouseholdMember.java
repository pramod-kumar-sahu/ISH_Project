package com.ish.intake.entity;

import com.ish.common.security.crypto.AesGcmAttributeConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "household_members")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseholdMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private BenefitApplication application;

    @Column(name = "member_uuid", nullable = false, unique = true, length = 36)
    private String memberUuid;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "relationship_to_head", nullable = false, length = 50)
    private String relationshipToHead;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "gender", nullable = false, length = 20)
    private String gender;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(name = "ssn_encrypted", nullable = false, length = 255)
    private String ssnEncrypted;

    @Column(name = "ssn_masked", nullable = false, length = 11)
    private String ssnMasked;

    @Column(name = "ssn_search_hash", nullable = false, length = 64)
    private String ssnSearchHash;

    @Builder.Default
    @Column(name = "is_us_citizen", nullable = false)
    private boolean usCitizen = true;

    @Builder.Default
    @Column(name = "is_pregnant", nullable = false)
    private boolean pregnant = false;

    @Builder.Default
    @Column(name = "is_disabled", nullable = false)
    private boolean disabled = false;

    @Builder.Default
    @Column(name = "is_applying_for_benefits", nullable = false)
    private boolean applyingForBenefits = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    private String createdBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 100)
    private String updatedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Builder.Default
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeclaredIncome> incomes = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeclaredAsset> assets = new ArrayList<>();

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.memberUuid == null || this.memberUuid.isBlank()) this.memberUuid = UUID.randomUUID().toString();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
        if (this.createdBy == null || this.createdBy.isBlank()) this.createdBy = "SYSTEM";
        if (this.updatedBy == null || this.updatedBy.isBlank()) this.updatedBy = this.createdBy;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
