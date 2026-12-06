package com.ish.cases.dto.response;

import com.ish.cases.entity.TaskPriority;
import com.ish.cases.entity.TaskStatus;
import com.ish.cases.entity.TaskType;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaseTaskResponse {

    private String taskUuid;
    private String caseNumber;
    private TaskType taskType;
    private String title;
    private String description;
    private TaskPriority priority;
    private TaskStatus taskStatus;
    private String assignedTo;
    private LocalDate dueDate;
    private String completedBy;
    private Instant completedAt;
    private Instant createdAt;
}
