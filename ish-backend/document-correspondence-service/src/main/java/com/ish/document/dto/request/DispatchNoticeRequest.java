package com.ish.document.dto.request;

import com.ish.document.entity.DeliveryChannel;
import com.ish.document.entity.NoticeTemplateCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DispatchNoticeRequest {

    @Size(max = 32)
    private String caseNumber;

    @Size(max = 32)
    private String applicationNumber;

    @NotBlank
    @Size(max = 100)
    private String citizenUsername;

    @NotNull
    private NoticeTemplateCode templateCode;

    @Builder.Default
    private DeliveryChannel deliveryChannel = DeliveryChannel.PORTAL_INBOX;

    @Size(max = 200)
    private String customSubject;

    private Map<String, String> templateVariables;
}
