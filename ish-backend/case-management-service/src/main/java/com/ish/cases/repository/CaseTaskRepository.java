package com.ish.cases.repository;

import com.ish.cases.entity.CaseTask;
import com.ish.cases.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CaseTaskRepository extends JpaRepository<CaseTask, Long> {

    Optional<CaseTask> findByTaskUuid(String taskUuid);

    List<CaseTask> findByCaseNumberOrderByDueDateAsc(String caseNumber);

    List<CaseTask> findByAssignedToAndTaskStatusInOrderByDueDateAsc(String assignedTo, List<TaskStatus> statuses);

    List<CaseTask> findAllByOrderByDueDateAsc();
}
