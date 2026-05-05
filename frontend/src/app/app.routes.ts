import { Routes } from '@angular/router';
import { authGuard } from './auth.guard';
import { AuthPageComponent } from './pages/auth-page.component';
import { AppShellComponent } from './pages/app-shell.component';
import { DashboardPageComponent } from './pages/dashboard-page.component';
import { PortsPageComponent } from './pages/ports-page.component';
import { ShipmentsPageComponent } from './pages/shipments-page.component';
import { PredictionsPageComponent } from './pages/predictions-page.component';

export const routes: Routes = [
  { path: 'auth', component: AuthPageComponent },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: DashboardPageComponent },
      { path: 'shipments', component: ShipmentsPageComponent },
      { path: 'ports', component: PortsPageComponent },
      { path: 'predictions', component: PredictionsPageComponent },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
