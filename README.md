# SupplyChain - Prediccion de Cuellos de Botella Portuarios

Aplicacion fullstack profesional construida con:

- **Frontend:** Angular 21 (UI ejecutiva estilo SaaS)
- **Backend:** Spring Boot 3 + JWT + JPA
- **Infra:** Docker + Docker Compose

## Objetivo del sistema

Detectar puertos con riesgo operacional alto mediante un puntaje compuesto de:

- Cola de buques
- Tiempo de turnaround
- Saturacion de patio
- Clima
- Disponibilidad laboral
- Demoras aduaneras

## Referencias de estilo visual

Se tomo como inspiracion de UI/UX moderna los patrones de dashboards de:

- Linear
- Vercel
- Stripe

Principios aplicados: diseno minimalista, tarjetas KPI limpias, tabla operacional clara, gradientes sobrios y jerarquia tipografica.

## Modulos implementados

### Backend (`/backend`)
- Registro y login JWT
- Endpoints protegidos con Bearer Token
- Seed automatico de datos (metricas portuarias + usuario admin)
- Recalculo de predicciones bajo demanda
- API principal:
  - `POST /api/auth/register`
  - `POST /api/auth/login`
  - `GET /api/dashboard/overview`
  - `POST /api/dashboard/rebuild-predictions`

### Frontend (`/frontend`)
- Login y registro
- Dashboard ejecutivo con:
  - KPIs operativos
  - Tabla de puertos y nivel de riesgo
  - Boton para recalcular predicciones
- Persistencia de sesion en `localStorage`

## Credenciales de prueba

- Analista:
  - Correo: `analyst@supplychain.local`
  - Password: `Analyst123!`
- Operador:
  - Correo: `operator@supplychain.local`
  - Password: `Operator123!`

## Ejecutar en local (sin Docker)

### 1) Backend
```bash
cd backend
./mvnw spring-boot:run
```
En Windows PowerShell:
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 2) Frontend
```bash
cd frontend
npm install
npm start
```

- Frontend: [http://localhost:4200](http://localhost:4200)
- Backend: [http://localhost:8080](http://localhost:8080)
- H2 Console: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)

## Ejecutar con Docker

Desde la raiz del proyecto:
```bash
docker compose up --build
```

O el mismo arranque con npm (también usa Docker):
```bash
npm install
npm start
```

- En segundo plano: `npm run start:detach` — detener: `npm run stop`

- Variables de entorno (opcional): crea un archivo `.env` usando `.env.example` y cambia `JWT_SECRET`.

- Frontend: [http://localhost:4200](http://localhost:4200)
- Backend: [http://localhost:8080](http://localhost:8080)

## Despliegue (solo backend) en AWS EC2 (Free Tier)

Backend desplegado como contenedor Docker en una instancia EC2 (Amazon Linux) y expuesto en el puerto `8080`.

- URL: `http://23.20.67.162:8080`
- Nota: los endpoints protegidos devuelven `403/401` sin JWT (es esperado).

Guía reproducible: ver `DEPLOY_AWS_EC2.md`.
