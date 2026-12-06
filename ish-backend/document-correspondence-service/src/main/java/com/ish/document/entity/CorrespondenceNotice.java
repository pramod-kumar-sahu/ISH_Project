package com.ish.document.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "correspondence_notices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CorrespondenceNotice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "notice_uuid", nullable = false, unique = true, length = 36)
    private String noticeUuid = UUID.randomUUID().toString();

    @Column(name = "case_number", length = 32)
    private String caseNumber;

    @Column(name = "application_number", length = 32)
    private String applicationNumber;

    @Column(name = "citizen_username", nullable = false, length = 100)
    private String citizenUsername;

    @Enumerated(EnumType.STRING)
    @Column(name = "template_code", nullable = false, length = 40)
    private NoticeTemplateCode templateCode;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "body_rendered", nullable = false, columnDefinition = "TEXT")
    private String bodyRendered;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_channel", nullable = false, length = 25)
    private DeliveryChannel deliveryChannel = DeliveryChannel.PORTAL_INBOX;

    @Builder.Default
    @Column(name = "delivery_status", nullable = false, length = 25)
    private String deliveryStatus = "DELIVERED";

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "dispatched_by", nullable = false, length = 100)
    private String dispatchedBy;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
