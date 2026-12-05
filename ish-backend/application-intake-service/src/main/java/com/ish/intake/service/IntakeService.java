package com.ish.intake.service;

import com.ish.common.dto.pagination.PagedResponse;
import com.ish.intake.dto.request.AddAssetRequest;
import com.ish.intake.dto.request.AddExpenseRequest;
import com.ish.intake.dto.request.AddHouseholdMemberRequest;
import com.ish.intake.dto.request.CreateApplicationRequest;
import com.ish.intake.dto.request.AddIncomeRequest;
import com.ish.intake.dto.request.SubmitApplicationRequest;
import com.ish.intake.dto.response.ApplicationResponse;
import com.ish.intake.dto.response.ApplicationStatusResponse;
import com.ish.intake.dto.response.AssetResponse;
import com.ish.intake.dto.response.ExpenseResponse;
import com.ish.intake.dto.response.HouseholdMemberResponse;
import com.ish.intake.dto.response.IncomeResponse;
import com.ish.intake.entity.ApplicationStatus;
import org.springframework.data.domain.Pageable;

public interface IntakeService {

    ApplicationResponse createApplication(CreateApplicationRequest request, String actorUuid, String actorUsername, boolean isStaff);

    ApplicationResponse getApplication(String applicationNumber, String actorUuid, boolean isStaff);

    ApplicationStatusResponse getApplicationStatus(String applicationNumber, String actorUuid, boolean isStaff);

    PagedResponse<ApplicationResponse> listMyApplications(String citizenUuid, Pageable pageable);

    PagedResponse<ApplicationResponse> searchApplications(String search, ApplicationStatus status, Boolean expedited, Pageable pageable);

    HouseholdMemberResponse addHouseholdMember(String applicationNumber, AddHouseholdMemberRequest request, String actorUuid, String actorUsername, boolean isStaff);

    IncomeResponse addIncome(String applicationNumber, AddIncomeRequest request, String actorUuid, boolean isStaff);

    AssetResponse addAsset(String applicationNumber, AddAssetRequest request, String actorUuid, boolean isStaff);

    ExpenseResponse addExpense(String applicationNumber, AddExpenseRequest request, String actorUuid, boolean isStaff);

    ApplicationResponse submitApplication(String applicationNumber, SubmitApplicationRequest request, String actorUuid, String actorUsername, boolean isStaff);
}
