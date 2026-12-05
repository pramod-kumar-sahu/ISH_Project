package com.ish.auth.service;

import com.ish.auth.dto.request.CreateUserRequest;
import com.ish.auth.dto.request.UpdateUserRolesRequest;
import com.ish.auth.dto.request.UpdateUserStatusRequest;
import com.ish.auth.dto.response.RoleResponse;
import com.ish.auth.dto.response.SystemStatusResponse;
import com.ish.auth.dto.response.UserResponse;
import com.ish.common.dto.pagination.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserManagementService {

    UserResponse getCurrentUserProfile(String userUuid);

    PagedResponse<UserResponse> searchUsers(String search, String roleName, Boolean active, Pageable pageable);

    UserResponse getUserByUuid(String userUuid);

    UserResponse createUser(CreateUserRequest request, String actorUsername, String actorRole, String clientIp);

    UserResponse updateUserRoles(String userUuid, UpdateUserRolesRequest request,
                                 String actorUsername, String actorRole, String clientIp);

    UserResponse updateUserStatus(String userUuid, UpdateUserStatusRequest request,
                                  String actorUsername, String actorRole, String clientIp);

    List<RoleResponse> listAllRoles();

    SystemStatusResponse getSystemStatus();
}
