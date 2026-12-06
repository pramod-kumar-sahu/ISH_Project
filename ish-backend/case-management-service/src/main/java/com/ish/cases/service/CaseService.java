package com.ish.cases.service;

import com.ish.cases.dto.request.*;
import com.ish.cases.dto.response.*;
import com.ish.cases.entity.AppointmentStatus;
import com.ish.cases.entity.CaseStatus;
import com.ish.common.dto.pagination.PagedResponse;

import java.util.List;

public interface CaseService {

    BenefitCaseResponse openCase(OpenCaseRequest request);

    BenefitCaseResponse supervisorApprove(String caseNumber, SupervisorApprovalRequest request);

    BenefitCaseResponse getCaseByNumber(String caseNumber);

    PagedResponse<BenefitCaseResponse> getMyCases(int page, int size);

    PagedResponse<BenefitCaseResponse> searchCases(CaseStatus status, int page, int size);

    BenefitCaseResponse updateCaseStatus(String caseNumber, UpdateCaseStatusRequest request);

    CaseNoteResponse addNote(String caseNumber, CreateCaseNoteRequest request);

    List<CaseNoteResponse> getNotesForCase(String caseNumber);

    CaseTaskResponse createTask(CreateCaseTaskRequest request);

    List<CaseTaskResponse> getMyTaskQueue();

    List<CaseTaskResponse> getTasksForCase(String caseNumber);

    CaseTaskResponse updateTaskStatus(String taskUuid, UpdateTaskStatusRequest request);

    AppointmentResponse scheduleAppointment(CreateAppointmentRequest request);

    List<AppointmentResponse> getAppointmentsForCase(String caseNumber);

    AppointmentResponse updateAppointmentStatus(String appointmentUuid, AppointmentStatus status);
}
