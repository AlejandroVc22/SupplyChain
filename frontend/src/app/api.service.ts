import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthResponse, ChartPoint, DashboardOverviewResponse, OccupancyTrendPoint, Port, PortInsight, Shipment } from './app.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = 'http://localhost:8080/api';

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiBase}/auth/login`, { email, password });
  }

  register(fullName: string, email: string, password: string, role: 'OPERATOR' | 'ANALYST'): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiBase}/auth/register`, { fullName, email, password, role });
  }

  getOverview(token: string): Observable<DashboardOverviewResponse> {
    return this.http.get<DashboardOverviewResponse>(`${this.apiBase}/dashboard/overview`);
  }

  rebuildPredictions(token: string): Observable<void> {
    return this.http.post<void>(`${this.apiBase}/dashboard/rebuild-predictions`, {});
  }

  listPorts(token: string): Observable<Port[]> {
    return this.http.get<Port[]>(`${this.apiBase}/ports`);
  }

  createPort(token: string, payload: Omit<Port, 'id' | 'occupancyPct'>): Observable<Port> {
    return this.http.post<Port>(`${this.apiBase}/ports`, payload);
  }

  updatePort(token: string, id: number, payload: Omit<Port, 'id' | 'occupancyPct'>): Observable<Port> {
    return this.http.put<Port>(`${this.apiBase}/ports/${id}`, payload);
  }

  deletePort(token: string, id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiBase}/ports/${id}`);
  }

  listShipments(token: string): Observable<Shipment[]> {
    return this.http.get<Shipment[]>(`${this.apiBase}/shipments`);
  }

  createShipment(token: string, payload: Omit<Shipment, 'id' | 'portName'>): Observable<Shipment> {
    return this.http.post<Shipment>(`${this.apiBase}/shipments`, payload);
  }

  updateShipment(token: string, id: number, payload: Omit<Shipment, 'id' | 'portName'>): Observable<Shipment> {
    return this.http.put<Shipment>(`${this.apiBase}/shipments/${id}`, payload);
  }

  deleteShipment(token: string, id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiBase}/shipments/${id}`);
  }

  shipmentsByPort(token: string): Observable<ChartPoint[]> {
    return this.http.get<ChartPoint[]>(`${this.apiBase}/charts/shipments-by-port`);
  }

  occupancyTrend(token: string): Observable<OccupancyTrendPoint[]> {
    return this.http.get<OccupancyTrendPoint[]>(`${this.apiBase}/charts/occupancy-trend`);
  }

  portInsight(portId: number): Observable<PortInsight> {
    return this.http.get<PortInsight>(`${this.apiBase}/predictions/port?portId=${portId}`);
  }

  simulate(portId: number, additionalArrivalsNext24h: number): Observable<PortInsight> {
    return this.http.get<PortInsight>(`${this.apiBase}/predictions/simulate?portId=${portId}&additionalArrivalsNext24h=${additionalArrivalsNext24h}`);
  }
}
