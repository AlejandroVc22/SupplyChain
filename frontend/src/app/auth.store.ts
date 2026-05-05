import { Injectable, signal } from '@angular/core';

export type UserRole = 'OPERATOR' | 'ANALYST' | 'ADMIN';

@Injectable({ providedIn: 'root' })
export class AuthStore {
  readonly token = signal(localStorage.getItem('sc_token') ?? '');
  readonly fullName = signal(localStorage.getItem('sc_name') ?? '');
  readonly role = signal<UserRole>((localStorage.getItem('sc_role') as UserRole) ?? 'OPERATOR');

  isAuthenticated(): boolean {
    return !!this.token();
  }

  setSession(token: string, fullName: string, role: string): void {
    this.token.set(token);
    this.fullName.set(fullName);
    this.role.set((role as UserRole) ?? 'OPERATOR');
    localStorage.setItem('sc_token', token);
    localStorage.setItem('sc_name', fullName);
    localStorage.setItem('sc_role', role);
  }

  clear(): void {
    this.token.set('');
    this.fullName.set('');
    this.role.set('OPERATOR');
    localStorage.removeItem('sc_token');
    localStorage.removeItem('sc_name');
    localStorage.removeItem('sc_role');
  }
}

