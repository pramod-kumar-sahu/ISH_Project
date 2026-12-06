package com.ish.document.repository;

import com.ish.document.entity.CorrespondenceNotice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CorrespondenceNoticeRepository extends JpaRepository<CorrespondenceNotice, Long> {

    Optional<CorrespondenceNotice> findByNoticeUuid(String noticeUuid);

    List<CorrespondenceNotice> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);
}
