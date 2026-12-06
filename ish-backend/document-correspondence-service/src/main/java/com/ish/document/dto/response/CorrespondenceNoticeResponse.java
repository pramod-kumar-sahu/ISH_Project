package com.ish.document.dto.response;

import com.ish.document.entity.DeliveryChannel;
import com.ish.document.entity.NoticeTemplateCode;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CorrespondenceNoticeResponse {

    private String noticeUuid;
    private String caseNumber;
    private String applicationNumber;
    private String citizenUsername;
    private NoticeTemplateCode templateCode;
    private String subject;
    private String bodyRendered;
    private DeliveryChannel deliveryChannel;
    private String deliveryStatus;
    private Instant readAt;
    private String dispatchedBy;
    private Instant createdAt;
}
