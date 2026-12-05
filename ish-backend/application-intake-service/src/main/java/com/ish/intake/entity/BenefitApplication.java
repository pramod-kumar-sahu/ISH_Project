package com.ish.intake.entity;

import com.ish.common.security.crypto.AesGcmAttributeConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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

/**
 * Aggregate root representing a citizen's multi-program benefit application.
 */
@Entity
@Table(name = "applications")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenefitApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_number", nullable = false, unique = true, length = 30)
    private String applicationNumber;

    @Column(name = "citizen_user_uuid", nullable = false, length = 36)
    private String citizenUserUuid;

    @Column(name = "primary_applicant_name", nullable = false, length = 200)
    private String primaryApplicantName;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(name = "primary_applicant_ssn_encrypted", nullable = false, length = 255)
    private String primaryApplicantSsnEncrypted;

    @Column(name = "primary_applicant_ssn_masked", nullable = false, length = 11)
    private String primaryApplicantSsnMasked;

    @Column(name = "primary_applicant_ssn_search_hash", nullable = false, length = 64)
    private String primaryApplicantSsnSearchHash;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "residential_address_line1", nullable = false, length = 255)
    private String residentialAddressLine1;

    @Column(name = "residential_address_line2", length = 255)
    private String residentialAddressLine2;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "state", nullable = false, length = 2)
    private String state;

    @Column(name = "zip_code", nullable = false, length = 10)
    private String zipCode;

    @Column(name = "county", nullable = false, length = 100)
    private String county;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "programs_requested", nullable = false, columnDefinition = "json")
    private String programsRequestedJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ApplicationStatus status;

    @Builder.Default
    @Column(name = "is_expedited", nullable = false)
    private boolean expedited = false;

    @Column(name = "submission_timestamp")
    private Instant submissionTimestamp;

    @Column(name = "statutory_deadline_date")
    private LocalDate statutoryDeadlineDate;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "duplicate_check_status", nullable = false, length = 30)
    private DuplicateCheckStatus duplicateCheckStatus = DuplicateCheckStatus.NOT_CHECKED;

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
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HouseholdMember> householdMembers = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeclaredExpense> expenses = new ArrayList<>();

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
        if (this.createdBy == null || this.createdBy.isBlank()) this.createdBy = "SYSTEM";
        if (this.updatedBy == null || this.updatedBy.isBlank()) this.updatedBy = this.createdBy;
        if (this.status == null) this.status = ApplicationStatus.DRAFT;
        if (this.duplicateCheckStatus == null) this.duplicateCheckStatus = DuplicateCheckStatus.NOT_CHECKED;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
