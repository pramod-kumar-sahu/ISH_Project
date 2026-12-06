package com.ish.payment.repository;

import com.ish.payment.entity.AccountStatus;
import com.ish.payment.entity.BenefitAccount;
import com.ish.payment.entity.ProgramType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BenefitAccountRepository extends JpaRepository<BenefitAccount, Long> {

    Optional<BenefitAccount> findByCaseNumber(String caseNumber);

    List<BenefitAccount> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    List<BenefitAccount> findByProgramTypeAndAccountStatus(ProgramType programType, AccountStatus status);

    Page<BenefitAccount> findByProgramTypeAndAccountStatus(ProgramType programType, AccountStatus status, Pageable pageable);
}
