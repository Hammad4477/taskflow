# TaskFlow

![CI](https://github.com/Hammad4477/taskflow/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![React](https://img.shields.io/badge/React-19-61dafb)
![TypeScript](https://img.shields.io/badge/TypeScript-strict-3178c6)
![Kubernetes](https://img.shields.io/badge/Kubernetes-ready-326ce5)

A full-stack **Kanban task board**: a **Spring Boot** REST API with JWT login and PostgreSQL, a **React +
TypeScript** single-page app with drag and drop, packaged with **Docker** and deployable to **Kubernetes**
(manifests included, with an AWS guide).

![TaskFlow board](docs/images/board.png)

## Features

- Sign up and sign in (JWT, BCrypt-hashed passwords)
- Multiple boards per user, each with **To do / In progress / Done** columns
- **Drag and drop** cards between and within columns, with optimistic UI updates that roll back if the server refuses
- Priorities, due dates, **overdue** highlighting and a progress bar per board
- Search across task titles and descriptions (debounced)
- Responsive layout (columns stack on small screens)

## Architecture

```mermaid
flowchart LR
    B[Browser] -->|"/"| N[nginx: React SPA]
    N -->|"/api/*"| S[Spring Boot API]
    S --> P[(PostgreSQL)]
```

In Kubernetes each box is a Deployment/StatefulSet with its own Service, behind an Ingress.

| Folder | What it is |
|---|---|
| `backend/` | Spring Boot 3.5, Spring Security (OAuth2 resource server, JWT), Spring Data JPA, Flyway |
| `frontend/` | React 19, TypeScript (strict), Vite, Vitest + Testing Library, served by nginx |
| `k8s/` | Namespace, PostgreSQL StatefulSet, backend Deployment with probes + HPA, frontend Deployment, Ingress |
| `docs/aws-deployment.md` | Running on AWS: EC2 + Compose, or EKS + RDS |

### Backend design notes

- **Ordering without gaps.** Each card has a `position` inside its column. A move renumbers the source and target
  columns `0..n-1` in one transaction, so drag and drop never leaves duplicates or holes.
- **Ownership checks in the query.** Tasks are loaded with `where task.id = ? and board.ownerId = ?`; another user's
  board or task answers **404**, so its existence is not leaked.
- **Testable time.** A `Clock` bean decides what "today" is, so overdue logic is tested with a fixed date.
- **Optimistic locking** (`@Version`) on tasks and **Flyway** migrations for the schema.
- Errors are returned as **RFC 7807** `ProblemDetail` JSON, which the frontend shows to the user.

## Run it

### Docker Compose

```bash
docker compose up --build
```

Open http://localhost:3000 and create an account.

### Local development

```bash
docker run -d -p 5432:5432 -e POSTGRES_DB=taskflow -e POSTGRES_USER=app -e POSTGRES_PASSWORD=app postgres:16-alpine
cd backend && mvn spring-boot:run          # API on :8080, Swagger UI at /swagger-ui.html
cd frontend && npm install && npm run dev  # UI on :5173, proxies /api to :8080
```

### Kubernetes

```bash
cp k8s/secret.example.yaml k8s/secret.yaml   # set real values
kubectl apply -f k8s/secret.yaml
kubectl apply -k k8s/
```

See [docs/aws-deployment.md](docs/aws-deployment.md) for AWS (EKS + RDS).

## Tests

```bash
cd backend && mvn verify   # unit + Testcontainers integration tests, JaCoCo 80% coverage gate
cd frontend && npm test    # Vitest + React Testing Library
```

CI runs both on every push and then publishes Docker images to GitHub Container Registry.

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | Create account, returns a JWT |
| POST | `/api/auth/login` | Sign in, returns a JWT |
| GET / POST | `/api/boards` | List / create boards |
| PUT / DELETE | `/api/boards/{id}` | Rename / delete a board |
| GET | `/api/boards/{id}/tasks?q=` | Tasks of a board, optional search |
| GET | `/api/boards/{id}/stats` | Counts per column, overdue count, % done |
| POST | `/api/boards/{id}/tasks` | Add a task |
| PUT | `/api/tasks/{id}` | Edit a task |
| PATCH | `/api/tasks/{id}/move` | Move to a column and position |
| DELETE | `/api/tasks/{id}` | Delete a task |

## License

MIT
