import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin, finalize } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthStore } from '../auth.store';
import { Port, Shipment } from '../app.models';

@Component({
  standalone: true,
  selector: 'app-shipments-page',
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="head">
        <div>
          <h2>Gestion de Envios (CRUD)</h2>
          <p class="muted">Operador puede crear/editar. Analista puede eliminar.</p>
        </div>
        <button class="ghost" type="button" (click)="load()">Actualizar</button>
      </div>

      <form class="grid" [formGroup]="form" (ngSubmit)="save()">
        <select formControlName="portId">
          @for (p of ports(); track p.id) {
            <option [ngValue]="p.id">{{ p.name }}</option>
          }
        </select>
        <input formControlName="arrivalDateTime" type="datetime-local" />
        <input formControlName="cargoType" placeholder="Tipo de carga (ej: Contenedores)" />
        <select formControlName="status">
          <option value="IN_TRANSIT">En transito</option>
          <option value="AT_PORT">En puerto</option>
          <option value="HELD">Retenido</option>
        </select>
        <button class="primary" type="submit" [disabled]="loading()">{{ editingId() ? 'Guardar' : 'Crear' }}</button>
        <button class="ghost" type="button" (click)="reset()">Limpiar</button>
      </form>

      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Puerto</th>
              <th>Llegada</th>
              <th>Carga</th>
              <th>Estado</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (s of shipments(); track s.id) {
              <tr>
                <td>{{ s.id }}</td>
                <td>{{ s.portName }}</td>
                <td>{{ s.arrivalDateTime | date:'short' }}</td>
                <td>{{ s.cargoType }}</td>
                <td>{{ s.status }}</td>
                <td>
                  <button class="ghost" type="button" (click)="edit(s)">Editar</button>
                  @if (s.status === 'HELD') {
                    <button class="ghost" type="button" (click)="quickStatus(s, 'IN_TRANSIT')">Liberar</button>
                  }
                  @if (s.status === 'AT_PORT') {
                    <button class="ghost" type="button" (click)="quickStatus(s, 'IN_TRANSIT')">Despachar</button>
                  }
                  @if (canDelete()) {
                    <button class="danger" type="button" (click)="remove(s.id)">Eliminar</button>
                  }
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
    .grid { display:grid; grid-template-columns: 2fr 2fr 2fr 1fr auto auto; gap: .5rem; margin: 1rem 0; }
    input, select { border: 1px solid rgb(148 163 184 / 35%); background: rgb(15 23 42 / 70%); color: #e2e8f0; padding: 0.65rem 0.75rem; border-radius: 10px; outline: none; }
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
export class ShipmentsPageComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthStore);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(false);
  readonly ports = signal<Port[]>([]);
  readonly shipments = signal<Shipment[]>([]);
  readonly editingId = signal<number | null>(null);
  readonly message = signal('');
  readonly error = signal('');

  readonly canDelete = computed(() => this.auth.role() === 'ANALYST' || this.auth.role() === 'ADMIN');

  readonly form = this.fb.nonNullable.group({
    portId: [0, [Validators.required]],
    arrivalDateTime: ['', [Validators.required]],
    cargoType: ['', [Validators.required, Validators.minLength(2)]],
    status: ['IN_TRANSIT' as Shipment['status'], [Validators.required]],
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    const token = this.auth.token();
    forkJoin({
      ports: this.api.listPorts(token),
      shipments: this.api.listShipments(token),
    })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ ports, shipments }) => {
          this.ports.set(ports);
          this.shipments.set(shipments);
          if (ports.length && !this.form.getRawValue().portId) {
            this.form.patchValue({ portId: ports[0]!.id });
          }
          if (!this.form.getRawValue().arrivalDateTime) {
            this.form.patchValue({ arrivalDateTime: this.defaultArrivalLocal() });
          }
          this.error.set('');
        },
        error: (err) => this.error.set(err?.error?.message ?? 'No se pudieron cargar los envios.'),
      });
  }

  edit(s: Shipment): void {
    this.editingId.set(s.id);
    this.form.setValue({
      portId: s.portId,
      arrivalDateTime: this.toLocalInput(s.arrivalDateTime),
      cargoType: s.cargoType,
      status: s.status,
    });
  }

  reset(): void {
    this.editingId.set(null);
    const firstPort = this.ports()[0]?.id ?? 0;
    this.form.reset({ portId: firstPort, arrivalDateTime: this.defaultArrivalLocal(), cargoType: '', status: 'IN_TRANSIT' });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const token = this.auth.token();
    const raw = this.form.getRawValue();
    const payload = {
      portId: raw.portId,
      arrivalDateTime: this.fromLocalInput(raw.arrivalDateTime),
      cargoType: raw.cargoType,
      status: raw.status,
    };
    const id = this.editingId();
    this.loading.set(true);
    const req$ = id ? this.api.updateShipment(token, id, payload as any) : this.api.createShipment(token, payload as any);
    req$.pipe(finalize(() => this.loading.set(false))).subscribe({
      next: () => {
        this.message.set(id ? 'Envio actualizado.' : 'Envio creado.');
        this.reset();
        this.load();
      },
      error: (err) => this.error.set(err?.error?.message ?? 'No se pudo guardar el envio.'),
    });
  }

  remove(id: number): void {
    this.loading.set(true);
    this.api.deleteShipment(this.auth.token(), id).pipe(finalize(() => this.loading.set(false))).subscribe({
      next: () => {
        this.message.set('Envio eliminado.');
        this.load();
      },
      error: (err) => this.error.set(err?.error?.message ?? 'No se pudo eliminar.'),
    });
  }

  quickStatus(s: Shipment, next: Shipment['status']): void {
    const token = this.auth.token();
    this.loading.set(true);
    const payload = {
      portId: s.portId,
      arrivalDateTime: s.arrivalDateTime,
      cargoType: s.cargoType,
      status: next,
    };
    this.api.updateShipment(token, s.id, payload as any)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.message.set(next === 'IN_TRANSIT' ? 'Envio liberado/despachado.' : 'Estado actualizado.');
          this.load();
        },
        error: (err) => this.error.set(err?.error?.message ?? 'No se pudo actualizar el estado.'),
      });
  }

  private toLocalInput(iso: string): string {
    // Backend returns LocalDateTime (no timezone). Keep it stable.
    return iso.length >= 16 ? iso.slice(0, 16) : iso;
  }

  private fromLocalInput(value: string): string {
    // Backend espera LocalDateTime sin zona; mandamos "YYYY-MM-DDTHH:mm:00"
    return value.length === 16 ? `${value}:00` : value;
  }

  private defaultArrivalLocal(): string {
    const d = new Date(Date.now() + 60 * 60 * 1000);
    const pad = (n: number) => `${n}`.padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
}

