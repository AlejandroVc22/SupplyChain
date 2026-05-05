export interface AuthResponse {
  token: string;
  fullName: string;
  role: string;
  expiresAt: string;
}

export interface PortStatus {
  portId: number;
  portName: string;
  maxCapacity: number;
  currentCapacity: number;
  remainingCapacity: number;
  occupancyPct: number;
  pressurePct: number;
  estimatedWaitHours: number;
  activeShipments: number;
  status: 'NORMAL' | 'RISK' | 'CONGESTIONED';
  alert: string | null;
}

export interface Prediction {
  portName: string;
  region: string;
  predictionDate: string;
  riskScore: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  primaryDriver: string;
  recommendation: string;
}

export interface DashboardOverviewResponse {
  kpis: {
    monitoredPorts: number;
    criticalPorts: number;
    avgRiskScore: number;
    topRiskPort: string;
  };
  predictions: Prediction[];
  ports: PortStatus[];
}

export interface Port {
  id: number;
  name: string;
  maxCapacity: number;
  currentCapacity: number;
  occupancyPct: number;
  avgUnloadHours: number;
}

export interface Shipment {
  id: number;
  portId: number;
  portName: string;
  arrivalDateTime: string;
  cargoType: string;
  status: 'IN_TRANSIT' | 'AT_PORT' | 'HELD';
}

export interface ChartPoint {
  label: string;
  value: number;
}

export interface OccupancyTrendPoint {
  date: string;
  portName: string;
  occupancyPct: number;
}

export interface PortInsight {
  portId: number;
  portName: string;
  occupancyPct: number;
  pressurePct: number;
  arrivalsNext24h: number;
  activeShipments: number;
  estimatedWaitHours: number;
  congestionProbabilityPct: number;
  estimatedCongestionInHours: number;
  status: 'NORMAL' | 'RISK' | 'CONGESTIONED';
  alert: string | null;
}
