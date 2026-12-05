export interface UserResponse {
  userUuid: string;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  phoneNumber?: string | null;
  active: boolean;
  mfaEnabled: boolean;
  locked: boolean;
  accountLockedUntil?: string | null;
  roles: string[];
  permissions: string[];
  createdAt: string;
  updatedAt: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserResponse;
}

export interface LoginRequest {
  usernameOrEmail: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phoneNumber?: string;
}

export interface CreateUserRequest {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phoneNumber?: string;
  roles: string[];
}

export interface UpdateUserRolesRequest {
  roles: string[];
}

export interface UpdateUserStatusRequest {
  active: boolean;
  unlockAccount: boolean;
}

export interface RoleResponse {
  id: number;
  name: string;
  description: string;
  permissions: string[];
}

export interface AuditLogResponse {
  id: number;
  correlationId: string;
  actorId: string;
  actorRole: string;
  actorIp: string;
  actionType: string;
  resourceType: string;
  resourceId: string;
  previousState?: string | null;
  newState?: string | null;
  timestamp: string;
}

export interface SystemStatusResponse {
  serviceName: string;
  activeProfile: string;
  redisRevocationEnabled: boolean;
  kafkaAuditEnabled: boolean;
  totalUsers: number;
  activeUsers: number;
  totalRoles: number;
  totalAuditEvents: number;
  checkedAt: string;
}

export interface PagedResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
  first: boolean;
}

export interface FieldErrorItem {
  field: string;
  rejectedValue: unknown;
  message: string;
}

export interface ProblemDetailResponse {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  timestamp: string;
  correlationId?: string;
  fieldErrors?: FieldErrorItem[];
}
