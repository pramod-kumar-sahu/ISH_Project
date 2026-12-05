package com.ish.intake.repository;

import com.ish.intake.entity.HouseholdMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, Long> {
    Optional<HouseholdMember> findByMemberUuidAndApplicationApplicationNumber(String memberUuid, String applicationNumber);
}
