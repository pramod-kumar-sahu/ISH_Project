package com.ish.cases.dto.request;

import com.ish.cases.entity.TaskPriority;
import com.ish.cases.entity.TaskType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCaseTaskRequest {

    @NotBlank
    @Size(max = 32)
    private String caseNumber;

    @NotNull
    private TaskType taskType;

    @NotBlank
    @Size(max = 160)
    private String title;

    @Size(max = 500)
    private String description;

    @Builder.Default
    private TaskPriority priority = TaskPriority.MEDIUM;

    @Size(max = 100)
    private String assignedTo;

    private LocalDate dueDate;
}
