import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthStore } from '../auth.store';

@Component({
  standalone: true,
  selector: 'app-auth-page',
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="shell">
      <header class="topbar">
        <div>
          <p class="eyebrow">PortFlow AI</p>
          <h1>Acceso seguro</h1>
          <p class="subtitle">Registro/Login con JWT y roles (Operador / Analista).</p>
        </div>
      </header>

      <section class="auth-card">
        <div class="tabs">
          <button type="button" [class.active]="activeTab() === 'login'" (click)="selectTab('login')">Login</button>
          <button type="button" [class.active]="activeTab() === 'register'" (click)="selectTab('register')">Registro</button>
        </div>

        @if (activeTab() === 'login') {
          <form [formGroup]="loginForm" (ngSubmit)="submitLogin()">
            <label for="email">Correo</label>
            <input id="email" type="email" formControlName="email" placeholder="analyst@supplychain.local" />

            <label for="password">Password</label>
            <input id="password" type="password" formControlName="password" placeholder="******" />

            <button class="primary" type="submit" [disabled]="loading()">Ingresar</button>
          </form>
        } @else {
          <form [formGroup]="registerForm" (ngSubmit)="submitRegister()">
            <label for="fullName">Nombre</label>
            <input id="fullName" type="text" formControlName="fullName" placeholder="Tu nombre" />

            <label for="registerEmail">Correo</label>
            <input id="registerEmail" type="email" formControlName="email" placeholder="nombre@empresa.com" />

            <label for="role">Rol</label>
            <select id="role" formControlName="role">
              <option value="OPERATOR">Operador portuario</option>
              <option value="ANALYST">Analista logistico</option>
            </select>

            <label for="registerPassword">Password</label>
            <input id="registerPassword" type="password" formControlName="password" placeholder="Minimo 6 caracteres" />

            <button class="primary" type="submit" [disabled]="loading()">Crear cuenta</button>
          </form>
        }

        @if (errorMessage()) {
          <p class="alert error">{{ errorMessage() }}</p>
        }
      </section>
    </div>
  `,
  styles: [`
    .shell { max-width: 1100px; margin: 0 auto; padding: 2.5rem 1.2rem 3rem; }
    .topbar h1 { margin: 0.35rem 0; font-size: clamp(1.6rem, 3vw, 2.2rem); letter-spacing: -0.02em; color: #f8fafc; }
    .eyebrow { font-size: 0.76rem; text-transform: uppercase; letter-spacing: 0.14em; color: #7dd3fc; }
    .subtitle { color: #94a3b8; margin: 0; }
    .auth-card { background: linear-gradient(160deg, rgb(15 23 42 / 85%), rgb(15 23 42 / 55%)); border: 1px solid rgb(148 163 184 / 25%); border-radius: 18px; padding: 1.3rem; backdrop-filter: blur(12px); box-shadow: 0 30px 80px rgb(2 6 23 / 55%); max-width: 520px; }
    .tabs { display: inline-flex; padding: 0.2rem; border-radius: 14px; background: rgb(15 23 42 / 40%); margin-bottom: 1rem; }
    .tabs button { border: 0; background: transparent; color: #cbd5e1; padding: 0.48rem 0.9rem; border-radius: 10px; cursor: pointer; }
    .tabs .active { background: #1d4ed8; color: #fff; }
    form { display: grid; gap: 0.56rem; }
    label { font-size: 0.87rem; color: #cbd5e1; }
    input, select { border: 1px solid rgb(148 163 184 / 35%); background: rgb(15 23 42 / 70%); color: #e2e8f0; padding: 0.65rem 0.75rem; border-radius: 10px; outline: none; }
    button { border-radius: 10px; border: 1px solid transparent; padding: 0.58rem 0.95rem; cursor: pointer; color: #e2e8f0; }
    .primary { background: linear-gradient(130deg, #2563eb, #0891b2); }
    .alert { margin: 0.9rem 0 0; border-radius: 10px; padding: 0.65rem 0.75rem; }
    .error { background: rgb(220 38 38 / 20%); color: #fecaca; }
  `],
})
export class AuthPageComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  readonly activeTab = signal<'login' | 'register'>('login');
  readonly loading = signal(false);
  readonly errorMessage = signal('');

  readonly loginForm = this.fb.nonNullable.group({
    email: ['analyst@supplychain.local', [Validators.required, Validators.email]],
    password: ['Analyst123!', [Validators.required, Validators.minLength(6)]],
  });

  readonly registerForm = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(3)]],
    email: ['', [Validators.required, Validators.email]],
    role: ['OPERATOR' as 'OPERATOR' | 'ANALYST', [Validators.required]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });

  selectTab(tab: 'login' | 'register'): void {
    this.activeTab.set(tab);
    this.errorMessage.set('');
  }

  submitLogin(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }
    const { email, password } = this.loginForm.getRawValue();
    this.loading.set(true);
    this.api.login(email, password)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.auth.setSession(res.token, res.fullName, res.role);
          this.router.navigateByUrl('/dashboard');
        },
        error: (err) => this.errorMessage.set(err?.error?.message ?? 'Error de autenticacion.'),
      });
  }

  submitRegister(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }
    const { fullName, email, password, role } = this.registerForm.getRawValue();
    this.loading.set(true);
    this.api.register(fullName, email, password, role)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.auth.setSession(res.token, res.fullName, res.role);
          this.router.navigateByUrl('/dashboard');
        },
        error: (err) => this.errorMessage.set(err?.error?.message ?? 'Error de registro.'),
      });
  }
}

