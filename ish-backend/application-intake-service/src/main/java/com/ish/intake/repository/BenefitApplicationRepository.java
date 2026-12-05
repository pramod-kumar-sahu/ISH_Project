package com.ish.intake.repository;

import com.ish.intake.entity.ApplicationStatus;
import com.ish.intake.entity.BenefitApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BenefitApplicationRepository extends JpaRepository<BenefitApplication, Long> {

    Optional<BenefitApplication> findByApplicationNumber(String applicationNumber);

    List<BenefitApplication> findByPrimaryApplicantSsnSearchHashAndStatusIn(
            String ssnSearchHash, Collection<ApplicationStatus> statuses);

    Page<BenefitApplication> findByCitizenUserUuid(String citizenUserUuid, Pageable pageable);

    @Query("""
            SELECT a FROM BenefitApplication a
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(a.applicationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.primaryApplicantName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:status IS NULL OR a.status = :status)
              AND (:expedited IS NULL OR a.expedited = :expedited)
            """)
    Page<BenefitApplication> searchApplications(
            @Param("search") String search,
            @Param("status") ApplicationStatus status,
            @Param("expedited") Boolean expedited,
            Pageable pageable);
}
