import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { AdminService } from '../../core/services/admin.service';
import { AuthService } from '../../core/services/auth.service';
import {
  AuditLogResponse,
  ProblemDetailResponse,
  RoleResponse,
  SystemStatusResponse,
  UserResponse
} from '../../core/models/auth.models';

type AdminTab = 'users' | 'roles' | 'audit';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, DatePipe],
  templateUrl: './admin-dashboard.component.html'
})
export class AdminDashboardComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly fb = inject(FormBuilder);
  readonly authService = inject(AuthService);

  readonly activeTab = signal<AdminTab>('users');
  readonly errorBanner = signal<string | null>(null);
  readonly successBanner = signal<string | null>(null);

  // System status
  readonly systemStatus = signal<SystemStatusResponse | null>(null);

  // Users state
  readonly users = signal<UserResponse[]>([]);
  readonly userPage = signal(0);
  readonly userTotalPages = signal(0);
  readonly userTotalElements = signal(0);
  searchQuery = '';
  roleFilter = '';
  activeFilter: '' | 'true' | 'false' = '';

  // Roles catalog
  readonly roles = signal<RoleResponse[]>([]);

  // Audit logs state
  readonly auditLogs = signal<AuditLogResponse[]>([]);
  readonly auditPage = signal(0);
  readonly auditTotalPages = signal(0);
  readonly auditTotalElements = signal(0);
  auditActorFilter = '';
  auditActionFilter = '';
  auditCorrelationFilter = '';

  // Modals / forms
  readonly showCreateModal = signal(false);
  readonly selectedRolesForCreate = signal<string[]>(['ROLE_CASEWORKER']);
  readonly editingUser = signal<UserResponse | null>(null);
  readonly selectedRolesForEdit = signal<string[]>([]);

  readonly createUserForm = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(4)]],
    email: ['', [Validators.required, Validators.email]],
    firstName: ['', [Validators.required]],
    lastName: ['', [Validators.required]],
    phoneNumber: [''],
    password: ['', [Validators.required, Validators.minLength(8)]]
  });

  ngOnInit(): void {
    this.loadSystemStatus();
    this.loadRoles();
    this.loadUsers(0);
  }

  switchTab(tab: AdminTab): void {
    this.activeTab.set(tab);
    this.clearAlerts();
    if (tab === 'users') {
      this.loadUsers(this.userPage());
    } else if (tab === 'roles') {
      this.loadRoles();
    } else {
      this.loadAuditLogs(0);
    }
  }

  loadSystemStatus(): void {
    if (!this.authService.hasAnyRole(['ROLE_SYS_ADMIN'])) {
      return;
    }
    this.adminService.getSystemStatus().subscribe({
      next: status => this.systemStatus.set(status),
      error: () => {}
    });
  }

  loadRoles(): void {
    this.adminService.listRoles().subscribe({
      next: roles => this.roles.set(roles),
      error: err => this.handleError(err)
    });
  }

  loadUsers(page: number): void {
    const activeVal =
      this.activeFilter === '' ? null : this.activeFilter === 'true';

    this.adminService
      .searchUsers({
        search: this.searchQuery.trim() || undefined,
        role: this.roleFilter || undefined,
        active: activeVal,
        page,
        size: 10
      })
      .subscribe({
        next: res => {
          this.users.set(res.content);
          this.userPage.set(res.pageNumber);
          this.userTotalPages.set(res.totalPages);
          this.userTotalElements.set(res.totalElements);
        },
        error: err => this.handleError(err)
      });
  }

  loadAuditLogs(page: number): void {
    this.adminService
      .searchAuditLogs({
        actorId: this.auditActorFilter.trim() || undefined,
        actionType: this.auditActionFilter.trim() || undefined,
        correlationId: this.auditCorrelationFilter.trim() || undefined,
        page,
        size: 15
      })
      .subscribe({
        next: res => {
          this.auditLogs.set(res.content);
          this.auditPage.set(res.pageNumber);
          this.auditTotalPages.set(res.totalPages);
          this.auditTotalElements.set(res.totalElements);
        },
        error: err => this.handleError(err)
      });
  }

  openCreateModal(): void {
    this.clearAlerts();
    this.createUserForm.reset();
    this.selectedRolesForCreate.set(['ROLE_CASEWORKER']);
    this.showCreateModal.set(true);
  }

  toggleCreateRole(roleName: string): void {
    const current = this.selectedRolesForCreate();
    if (current.includes(roleName)) {
      this.selectedRolesForCreate.set(current.filter(r => r !== roleName));
    } else {
      this.selectedRolesForCreate.set([...current, roleName]);
    }
  }

  submitCreateUser(): void {
    if (this.createUserForm.invalid || this.selectedRolesForCreate().length === 0) {
      this.createUserForm.markAllAsTouched();
      this.errorBanner.set('Fill in all required user fields and select at least one role.');
      return;
    }

    const raw = this.createUserForm.getRawValue();
    this.adminService
      .createUser({
        ...raw,
        roles: this.selectedRolesForCreate()
      })
      .subscribe({
        next: created => {
          this.showCreateModal.set(false);
          this.successBanner.set(`Provisioned user '${created.username}' successfully.`);
          this.loadUsers(0);
          this.loadSystemStatus();
        },
        error: err => this.handleError(err)
      });
  }

  openEditRolesModal(user: UserResponse): void {
    this.clearAlerts();
    this.editingUser.set(user);
    this.selectedRolesForEdit.set([...user.roles]);
  }

  toggleEditRole(roleName: string): void {
    const current = this.selectedRolesForEdit();
    if (current.includes(roleName)) {
      this.selectedRolesForEdit.set(current.filter(r => r !== roleName));
    } else {
      this.selectedRolesForEdit.set([...current, roleName]);
    }
  }

  submitEditRoles(): void {
    const target = this.editingUser();
    if (!target || this.selectedRolesForEdit().length === 0) {
      this.errorBanner.set('Select at least one role.');
      return;
    }

    this.adminService
      .updateUserRoles(target.userUuid, { roles: this.selectedRolesForEdit() })
      .subscribe({
        next: updated => {
          this.editingUser.set(null);
          this.successBanner.set(`Updated roles for '${updated.username}'.`);
          this.loadUsers(this.userPage());
          this.loadSystemStatus();
        },
        error: err => this.handleError(err)
      });
  }

  toggleUserActive(user: UserResponse): void {
    this.clearAlerts();
    this.adminService
      .updateUserStatus(user.userUuid, {
        active: !user.active,
        unlockAccount: false
      })
      .subscribe({
        next: updated => {
          this.successBanner.set(
            `Account '${updated.username}' is now ${updated.active ? 'active' : 'deactivated'}.`
          );
          this.loadUsers(this.userPage());
          this.loadSystemStatus();
        },
        error: err => this.handleError(err)
      });
  }

  unlockUser(user: UserResponse): void {
    this.clearAlerts();
    this.adminService
      .updateUserStatus(user.userUuid, {
        active: user.active,
        unlockAccount: true
      })
      .subscribe({
        next: updated => {
          this.successBanner.set(`Unlocked account '${updated.username}'.`);
          this.loadUsers(this.userPage());
        },
        error: err => this.handleError(err)
      });
  }

  private clearAlerts(): void {
    this.errorBanner.set(null);
    this.successBanner.set(null);
  }

  private handleError(err: HttpErrorResponse): void {
    const problem = err.error as ProblemDetailResponse | undefined;
    this.errorBanner.set(problem?.detail || 'Operation failed. Check permissions or server logs.');
  }
}
