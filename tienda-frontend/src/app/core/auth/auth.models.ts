export interface LoginRequest {
  email: string;
  password: string;
}

export interface AccessTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

/** SUPERADMIN: todo el panel y las cuentas. ADMIN: todo el panel menos las cuentas. CUSTOMER: solo compra. */
export type UserRole = 'SUPERADMIN' | 'ADMIN' | 'CUSTOMER';

export interface SessionUser {
  email: string;
  role: UserRole;
}
