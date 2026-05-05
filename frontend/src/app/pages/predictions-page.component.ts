import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthStore } from '../auth.store';
import { ChartPoint, OccupancyTrendPoint, Prediction } from '../app.models';

@Component({
  standalone: true,
  selector: 'app-predictions-page',
  imports: [CommonModule],
  template: `
    <section class="card">
      <div class="head">
        <div>
          <h2>Predicciones</h2>
          <p class="muted">Envios por puerto + ocupacion en el tiempo (desde metricas).</p>
        </div>
        <button class="ghost" type="button" (click)="load()">Actualizar</button>
      </div>

      <div class="grid-2">
        <article class="mini">
          <h3>Envios por puerto</h3>
          @for (p of shipmentsByPort(); track p.label) {
            <div class="bar-row">
              <span class="label">{{ p.label }}</span>
              <div class="bar">
                <div class="bar-fill" [style.width.%]="barPct(p.value, maxShipments())"></div>
              </div>
              <span class="val">{{ p.value }}</span>
            </div>
          }
        </article>

        <article class="mini">
          <h3>Ocupacion (historico reciente)</h3>
          @for (t of occupancyTrend(); track t.portName + t.date) {
            <div class="trend">
              <span class="label">{{ t.portName }}</span>
              <span class="date">{{ t.date }}</span>
              <span class="val">{{ t.occupancyPct }}%</span>
            </div>
          }
        </article>
      </div>

      <h3 style="margin-top: 1rem;">Top predicciones</h3>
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

      @if (error()) { <p class="alert error">{{ error() }}</p> }
    </section>
  `,
  styles: [`
    .card { background: linear-gradient(160deg, rgb(15 23 42 / 85%), rgb(15 23 42 / 55%)); border: 1px solid rgb(148 163 184 / 25%); border-radius: 18px; padding: 1.3rem; backdrop-filter: blur(12px); box-shadow: 0 30px 80px rgb(2 6 23 / 55%); }
    .head { display:flex; justify-content: space-between; gap: 1rem; align-items: center; flex-wrap: wrap; }
    h2 { margin:0; color:#f8fafc; }
    .muted { margin:.25rem 0 0; color:#94a3b8; }
    .grid-2 { display:grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: .8rem; margin-top: .8rem; }
    .mini { border: 1px solid rgb(148 163 184 / 20%); background: rgb(15 23 42 / 55%); border-radius: 12px; padding: .9rem; }
    h3 { margin: 0 0 .6rem; color:#e2e8f0; font-size: 1rem; }
    .bar-row { display:grid; grid-template-columns: 1.2fr 2fr auto; gap: .6rem; align-items:center; margin: .45rem 0; }
    .label { color:#cbd5e1; font-size: .9rem; overflow:hidden; text-overflow: ellipsis; white-space:nowrap; }
    .bar { height: 10px; background: rgb(148 163 184 / 18%); border-radius: 999px; overflow:hidden; }
    .bar-fill { height: 100%; background: linear-gradient(130deg, #2563eb, #0891b2); }
    .val { color:#e2e8f0; font-weight: 650; font-size: .9rem; }
    .trend { display:flex; justify-content: space-between; gap: .6rem; padding: .35rem 0; border-bottom: 1px solid rgb(148 163 184 / 12%); }
    .date { color:#94a3b8; font-size: .85rem; }
    .table-wrapper { overflow:auto; border: 1px solid rgb(148 163 184 / 20%); border-radius: 12px; margin-top: .6rem; }
    table { width:100%; border-collapse: collapse; min-width: 980px; }
    th, td { padding: .72rem; text-align:left; border-bottom: 1px solid rgb(148 163 184 / 14%); color:#e2e8f0; vertical-align: top; font-size: .9rem; }
    th { background: rgb(15 23 42 / 70%); color:#93c5fd; position: sticky; top:0; z-index:1; }
    .risk-pill { display:inline-block; padding: .18rem .48rem; border-radius: 999px; font-weight:650; }
    .risk-low { color:#86efac; background: rgb(22 163 74 / 25%); }
    .risk-medium { color:#fcd34d; background: rgb(217 119 6 / 22%); }
    .risk-high { color:#fdba74; background: rgb(234 88 12 / 25%); }
    .risk-critical { color:#fca5a5; background: rgb(220 38 38 / 28%); }
    button { border-radius: 10px; border: 1px solid transparent; padding: .58rem .95rem; cursor: pointer; color:#e2e8f0; }
    .ghost { border-color: rgb(148 163 184 / 45%); background: transparent; border: 1px solid; }
    .alert { margin: .9rem 0 0; border-radius: 10px; padding: .65rem .75rem; }
    .error { background: rgb(220 38 38 / 20%); color:#fecaca; }
  `],
})
export class PredictionsPageComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthStore);

  readonly loading = signal(false);
  readonly shipmentsByPort = signal<ChartPoint[]>([]);
  readonly occupancyTrend = signal<OccupancyTrendPoint[]>([]);
  readonly predictions = signal<Prediction[]>([]);
  readonly error = signal('');

  readonly maxShipments = computed(() => Math.max(1, ...this.shipmentsByPort().map(x => x.value)));

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    const token = this.auth.token();
    this.api.shipmentsByPort(token).subscribe({ next: (data) => this.shipmentsByPort.set(data) });
    this.api.occupancyTrend(token).subscribe({ next: (data) => this.occupancyTrend.set(data) });
    this.api.getOverview(token)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.predictions.set(res.predictions);
          this.error.set('');
        },
        error: () => this.error.set('No se pudo cargar predicciones.'),
      });
  }

  barPct(value: number, max: number): number {
    return Math.round((value / Math.max(1, max)) * 100);
  }

  riskClass(level: Prediction['riskLevel']): string {
    return `risk-${level.toLowerCase()}`;
  }
}

