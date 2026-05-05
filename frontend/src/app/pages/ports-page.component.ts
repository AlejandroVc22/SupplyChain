import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthStore } from '../auth.store';
import { Port } from '../app.models';

@Component({
  standalone: true,
  selector: 'app-ports-page',
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="head">
        <div>
          <h2>Gestion de Puertos (CRUD)</h2>
          <p class="muted">Analista puede crear/editar/eliminar. Operador solo visualiza.</p>
        </div>
        <button class="ghost" type="button" (click)="load()">Actualizar</button>
      </div>

      @if (canManage()) {
        <form class="grid" [formGroup]="form" (ngSubmit)="save()">
          <input formControlName="name" placeholder="Nombre del puerto" />
          <input formControlName="maxCapacity" type="number" placeholder="Capacidad maxima" />
          <input formControlName="currentCapacity" type="number" placeholder="Capacidad actual" />
          <input formControlName="avgUnloadHours" type="number" placeholder="Tiempo promedio descarga (h)" />
          <button class="primary" type="submit" [disabled]="loading()">{{ editingId() ? 'Guardar cambios' : 'Crear' }}</button>
          <button class="ghost" type="button" (click)="reset()">Limpiar</button>
        </form>
      }

      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Nombre</th>
              <th>Max</th>
              <th>Actual</th>
              <th>Ocupacion</th>
              <th>Descarga (h)</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (p of ports(); track p.id) {
              <tr>
                <td>{{ p.name }}</td>
                <td>{{ p.maxCapacity }}</td>
                <td>{{ p.currentCapacity }}</td>
                <td>{{ p.occupancyPct }}%</td>
                <td>{{ p.avgUnloadHours }}</td>
                <td>
                  @if (canManage()) {
                    <button class="ghost" type="button" (click)="edit(p)">Editar</button>
                    <button class="danger" type="button" (click)="remove(p.id)">Eliminar</button>
                  } @else { — }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (message()) { <p class="alert success">{{ message() }}</p> }
      @if (error()) { <p class="alert error">{{ error() }}</p> }
    </section>
  `,
  styles: [`
    .card { background: linear-gradient(160deg, rgb(15 23 42 / 85%), rgb(15 23 42 / 55%)); border: 1px solid rgb(148 163 184 / 25%); border-radius: 18px; padding: 1.3rem; backdrop-filter: blur(12px); box-shadow: 0 30px 80px rgb(2 6 23 / 55%); }
    .head { display:flex; justify-content: space-between; gap: 1rem; align-items: center; flex-wrap: wrap; }
    h2 { margin:0; color:#f8fafc; }
    .muted { margin:.25rem 0 0; color:#94a3b8; }
    .grid { display:grid; grid-template-columns: 2fr 1fr 1fr 1fr auto auto; gap: .5rem; margin: 1rem 0; }
    input { border: 1px solid rgb(148 163 184 / 35%); background: rgb(15 23 42 / 70%); color: #e2e8f0; padding: 0.65rem 0.75rem; border-radius: 10px; outline: none; }
    .table-wrapper { overflow:auto; border: 1px solid rgb(148 163 184 / 20%); border-radius: 12px; }
    table { width:100%; border-collapse: collapse; min-width: 980px; }
    th, td { padding: .72rem; text-align:left; border-bottom: 1px solid rgb(148 163 184 / 14%); color:#e2e8f0; vertical-align: top; font-size: .9rem; }
    th { background: rgb(15 23 42 / 70%); color:#93c5fd; position: sticky; top:0; z-index:1; }
    button { border-radius: 10px; border: 1px solid transparent; padding: .58rem .95rem; cursor: pointer; color:#e2e8f0; }
    .primary { background: linear-gradient(130deg, #2563eb, #0891b2); }
    .ghost { border-color: rgb(148 163 184 / 45%); background: transparent; border: 1px solid; }
    .danger { background: rgb(220 38 38 / 25%); border: 1px solid rgb(220 38 38 / 35%); }
    .alert { margin: .9rem 0 0; border-radius: 10px; padding: .65rem .75rem; }
    .error { background: rgb(220 38 38 / 20%); color:#fecaca; }
    .success { background: rgb(8 145 178 / 20%); color:#bae6fd; }
    @media (max-width: 980px) { .grid { grid-template-columns: 1fr; } }
  `],
})
export class PortsPageComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthStore);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(false);
  readonly ports = signal<Port[]>([]);
  readonly editingId = signal<number | null>(null);
  readonly message = signal('');
  readonly error = signal('');

  readonly canManage = computed(() => this.auth.role() === 'ANALYST' || this.auth.role() === 'ADMIN');

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(3)]],
    maxCapacity: [1000, [Validators.required, Validators.min(1)]],
    currentCapacity: [500, [Validators.required, Validators.min(0)]],
    avgUnloadHours: [18, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listPorts(this.auth.token())
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (ports) => {
          this.ports.set(ports);
          this.error.set('');
        },
        error: () => this.error.set('No se pudieron cargar los puertos.'),
      });
  }

  edit(p: Port): void {
    this.editingId.set(p.id);
    this.form.setValue({
      name: p.name,
      maxCapacity: p.maxCapacity,
      currentCapacity: p.currentCapacity,
      avgUnloadHours: p.avgUnloadHours,
    });
  }

  reset(): void {
    this.editingId.set(null);
    this.form.reset({ name: '', maxCapacity: 1000, currentCapacity: 500, avgUnloadHours: 18 });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const token = this.auth.token();
    const payload = this.form.getRawValue();
    const id = this.editingId();
    this.loading.set(true);
    const req$ = id
      ? this.api.updatePort(token, id, payload)
      : this.api.createPort(token, payload);
    req$
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.message.set(id ? 'Puerto actualizado.' : 'Puerto creado.');
          this.error.set('');
          this.reset();
          this.load();
        },
        error: (err) => this.error.set(err?.error?.message ?? 'No se pudo guardar el puerto.'),
      });
  }

  remove(id: number): void {
    this.loading.set(true);
    this.api.deletePort(this.auth.token(), id)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.message.set('Puerto eliminado.');
          this.load();
        },
        error: (err) => this.error.set(err?.error?.message ?? 'No se pudo eliminar.'),
      });
  }
}

