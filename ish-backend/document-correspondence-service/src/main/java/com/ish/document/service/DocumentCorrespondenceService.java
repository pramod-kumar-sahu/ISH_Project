package com.ish.document.service;

import com.ish.document.dto.request.DispatchNoticeRequest;
import com.ish.document.dto.request.ReviewDocumentRequest;
import com.ish.document.dto.response.CorrespondenceNoticeResponse;
import com.ish.document.dto.response.DocumentMetadataResponse;
import com.ish.document.entity.DocumentType;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentCorrespondenceService {

    DocumentMetadataResponse uploadDocument(MultipartFile file,
                                            DocumentType documentType,
                                            String applicationNumber,
                                            String caseNumber);

    Resource downloadDocument(String documentUuid);

    DocumentMetadataResponse getDocumentMetadata(String documentUuid);

    List<DocumentMetadataResponse> getMyDocuments();

    List<DocumentMetadataResponse> getDocumentsForApplication(String applicationNumber);

    List<DocumentMetadataResponse> listAllDocuments();

    DocumentMetadataResponse reviewDocument(String documentUuid, ReviewDocumentRequest request);

    CorrespondenceNoticeResponse dispatchNotice(DispatchNoticeRequest request);

    List<CorrespondenceNoticeResponse> getMyInboxNotices();

    CorrespondenceNoticeResponse markNoticeRead(String noticeUuid);
}
