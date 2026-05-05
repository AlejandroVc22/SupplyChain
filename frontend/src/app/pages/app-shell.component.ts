import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthStore } from '../auth.store';

@Component({
  standalone: true,
  selector: 'app-shell',
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="shell">
      <header class="topbar">
        <div>
          <p class="eyebrow">PortFlow AI</p>
          <h1>SmartPort Monitor</h1>
          <p class="subtitle">Dashboard ejecutivo · Envíos · Puertos · Predicciones</p>
        </div>
        <div class="user">
          <div class="who">
            <p class="name">{{ auth.fullName() || 'Usuario' }}</p>
          </div>
          <button class="ghost" type="button" (click)="logout()">Cerrar sesion</button>
        </div>
      </header>

      <nav class="nav">
        <a routerLink="/dashboard" routerLinkActive="active">Dashboard</a>
        <a routerLink="/shipments" routerLinkActive="active">Envios</a>
        <a routerLink="/ports" routerLinkActive="active">Puertos</a>
        <a routerLink="/predictions" routerLinkActive="active">Predicciones</a>
      </nav>

      <router-outlet />
    </div>
  `,
  styles: [`
    .shell { max-width: 1200px; margin: 0 auto; padding: 2.5rem 1.2rem 3rem; }
    .topbar { display:flex; justify-content: space-between; gap: 1rem; align-items: flex-start; margin-bottom: 1.2rem; }
    .topbar h1 { margin: 0.35rem 0; font-size: clamp(1.6rem, 3vw, 2.4rem); letter-spacing: -0.02em; color: #f8fafc; }
    .eyebrow { font-size: 0.76rem; text-transform: uppercase; letter-spacing: 0.14em; color: #7dd3fc; }
    .subtitle { color: #94a3b8; margin: 0; }
    .user { display:flex; gap: .8rem; align-items: center; }
    .who { text-align: right; }
    .name { margin:0; color:#e2e8f0; font-weight: 650; }
    /* role label removed from header */
    .nav { display:flex; gap: .5rem; flex-wrap: wrap; margin-bottom: 1rem; }
    .nav a { text-decoration:none; color:#cbd5e1; border: 1px solid rgb(148 163 184 / 25%); background: rgb(15 23 42 / 40%); padding: .5rem .8rem; border-radius: 999px; }
    .nav a.active { background: linear-gradient(130deg, #2563eb, #0891b2); color: #fff; border-color: transparent; }
    .ghost { border-color: rgb(148 163 184 / 45%); background: transparent; border-radius: 10px; border: 1px solid; padding: 0.58rem 0.95rem; cursor:pointer; color:#e2e8f0; }
  `],
})
export class AppShellComponent {
  readonly auth = inject(AuthStore);

  logout(): void {
    this.auth.clear();
    location.assign('/auth');
  }
}

