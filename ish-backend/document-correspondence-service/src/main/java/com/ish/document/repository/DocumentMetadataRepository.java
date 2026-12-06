package com.ish.document.repository;

import com.ish.document.entity.DocumentMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, Long> {

    Optional<DocumentMetadata> findByDocumentUuid(String documentUuid);

    List<DocumentMetadata> findByCitizenUsernameOrderByUploadedAtDesc(String citizenUsername);

    List<DocumentMetadata> findByApplicationNumberOrderByUploadedAtDesc(String applicationNumber);

    List<DocumentMetadata> findAllByOrderByUploadedAtDesc();
}
