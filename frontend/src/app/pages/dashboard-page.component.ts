import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthStore } from '../auth.store';
import { DashboardOverviewResponse, PortStatus, Prediction } from '../app.models';

@Component({
  standalone: true,
  selector: 'app-dashboard-page',
  imports: [CommonModule],
  template: `
    <section class="card">
      <div class="section-head">
        <div>
          <p class="welcome">Dashboard principal</p>
          <p class="meta">Ultima actualizacion: {{ lastRefresh() | date:'short' }}</p>
        </div>
      </div>

      <div class="kpi-grid">
        <article>
          <p>Puertos monitoreados</p>
          <h3>{{ kpis()?.monitoredPorts ?? 0 }}</h3>
        </article>
        <article>
          <p>Puertos criticos</p>
          <h3>{{ kpis()?.criticalPorts ?? 0 }}</h3>
        </article>
        <article>
          <p>Riesgo promedio</p>
          <h3>{{ kpis()?.avgRiskScore ?? 0 }}%</h3>
        </article>
        <article>
          <p>Mayor riesgo</p>
          <h3>{{ kpis()?.topRiskPort ?? 'N/A' }}</h3>
        </article>
      </div>

      <h2>Estado de puertos</h2>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Puerto</th>
              <th>Capacidad (restante)</th>
              <th>Ocupacion</th>
              <th>Presion</th>
              <th>Espera estimada</th>
              <th>Envios activos</th>
              <th>Estado</th>
              <th>Alerta</th>
            </tr>
          </thead>
          <tbody>
            @for (p of ports(); track p.portId) {
              <tr>
                <td>{{ p.portName }}</td>
                <td>{{ p.remainingCapacity }} / {{ p.maxCapacity }}</td>
                <td>{{ p.occupancyPct }}%</td>
                <td>{{ p.pressurePct }}%</td>
                <td>{{ p.estimatedWaitHours }}h</td>
                <td>{{ p.activeShipments }}</td>
                <td>
                  <span class="pill" [class]="statusClass(p.status)">
                    {{ statusLabel(p.status) }}
                  </span>
                </td>
                <td>{{ p.alert ?? '—' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      <h2>Alertas y predicciones</h2>
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Puerto</th>
              <th>Riesgo</th>
              <th>Nivel</th>
              <th>Driver</th>
              <th>Recomendacion</th>
            </tr>
          </thead>
          <tbody>
            @for (prediction of predictions(); track prediction.portName) {
              <tr>
                <td>{{ prediction.portName }}</td>
                <td>{{ prediction.riskScore }}%</td>
                <td><span class="risk-pill" [class]="riskClass(prediction.riskLevel)">{{ prediction.riskLevel }}</span></td>
                <td>{{ prediction.primaryDriver }}</td>
                <td>{{ prediction.recommendation }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (errorMessage()) {
        <p class="alert error">{{ errorMessage() }}</p>
      }
      @if (successMessage()) {
        <p class="alert success">{{ successMessage() }}</p>
      }
    </section>
  `,
  styles: [`
    .card { background: linear-gradient(160deg, rgb(15 23 42 / 85%), rgb(15 23 42 / 55%)); border: 1px solid rgb(148 163 184 / 25%); border-radius: 18px; padding: 1.3rem; backdrop-filter: blur(12px); box-shadow: 0 30px 80px rgb(2 6 23 / 55%); }
    .section-head { display:flex; justify-content: space-between; flex-wrap: wrap; gap: .8rem; margin-bottom: 1rem; }
    .welcome { margin:0; color:#e2e8f0; font-weight:650; }
    .meta { margin:.24rem 0 0; color:#94a3b8; }
    .actions { display:flex; gap: .55rem; }
    h2 { margin: 1.2rem 0 .6rem; color:#e2e8f0; font-size: 1.05rem; }
    .kpi-grid { display:grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: .8rem; margin-bottom: 1rem; }
    .kpi-grid article { border: 1px solid rgb(148 163 184 / 20%); background: rgb(15 23 42 / 55%); border-radius: 12px; padding: .8rem; }
    .kpi-grid p { margin:0; color:#94a3b8; }
    .kpi-grid h3 { margin:.38rem 0 0; color:#f8fafc; }
    .table-wrapper { overflow:auto; border: 1px solid rgb(148 163 184 / 20%); border-radius: 12px; }
    table { width:100%; border-collapse: collapse; min-width: 980px; }
    th, td { padding: .72rem; text-align:left; border-bottom: 1px solid rgb(148 163 184 / 14%); color:#e2e8f0; vertical-align: top; font-size: .9rem; }
    th { background: rgb(15 23 42 / 70%); color:#93c5fd; position: sticky; top:0; z-index:1; }
    .risk-pill { display:inline-block; padding: .18rem .48rem; border-radius: 999px; font-weight:650; }
    .risk-low { color:#86efac; background: rgb(22 163 74 / 25%); }
    .risk-medium { color:#fcd34d; background: rgb(217 119 6 / 22%); }
    .risk-high { color:#fdba74; background: rgb(234 88 12 / 25%); }
    .risk-critical { color:#fca5a5; background: rgb(220 38 38 / 28%); }
    .pill { display:inline-block; padding: .18rem .55rem; border-radius: 999px; font-weight:650; }
    .pill-green { color:#86efac; background: rgb(22 163 74 / 25%); }
    .pill-yellow { color:#fde68a; background: rgb(217 119 6 / 22%); }
    .pill-red { color:#fca5a5; background: rgb(220 38 38 / 28%); }
    .alert { margin: .9rem 0 0; border-radius: 10px; padding: .65rem .75rem; }
    .error { background: rgb(220 38 38 / 20%); color:#fecaca; }
    .success { background: rgb(8 145 178 / 20%); color:#bae6fd; }
    button { border-radius: 10px; border: 1px solid transparent; padding: .58rem .95rem; cursor: pointer; color:#e2e8f0; }
    .primary { background: linear-gradient(130deg, #2563eb, #0891b2); }
    .ghost { border-color: rgb(148 163 184 / 45%); background: transparent; }
  `],
})
export class DashboardPageComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthStore);

  readonly loading = signal(false);
  readonly errorMessage = signal('');
  readonly successMessage = signal('');
  readonly dashboard = signal<DashboardOverviewResponse | null>(null);
  readonly lastRefresh = signal(new Date());

  readonly kpis = computed(() => this.dashboard()?.kpis);
  readonly predictions = computed<Prediction[]>(() => this.dashboard()?.predictions ?? []);
  readonly ports = computed<PortStatus[]>(() => this.dashboard()?.ports ?? []);

  constructor() {
    this.loadOverview();
  }

  private loadOverview(): void {
    this.loading.set(true);
    this.api.getOverview(this.auth.token())
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.dashboard.set(res);
          this.lastRefresh.set(new Date());
          this.errorMessage.set('');
          this.successMessage.set('');
        },
        error: () => this.errorMessage.set('No se pudo cargar el dashboard. Verifica backend.'),
      });
  }

  riskClass(level: Prediction['riskLevel']): string {
    return `risk-${level.toLowerCase()}`;
  }

  statusClass(status: PortStatus['status']): string {
    if (status === 'CONGESTIONED') return 'pill pill-red';
    if (status === 'RISK') return 'pill pill-yellow';
    return 'pill pill-green';
  }

  statusLabel(status: PortStatus['status']): string {
    if (status === 'CONGESTIONED') return 'CONGESTIONADO';
    if (status === 'RISK') return 'RIESGO';
    return 'NORMAL';
  }
}

