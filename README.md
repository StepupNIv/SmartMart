# 🛒 SmartMart — Cloud-Native Grocery Store DevOps Project

> **Production-ready** full-stack Java Spring Boot grocery store with complete DevOps pipeline: Docker, Kubernetes, Jenkins CI/CD, Prometheus monitoring, and Grafana dashboards — deployed on AWS EC2 (Amazon Linux 2023).

---

## 🗺️ Architecture Overview

```
Internet → EC2 Security Group → Jenkins (CI/CD)
                               ↓ Build & Push
                           Docker Hub
                               ↓ Pull & Deploy
                        Minikube (Kubernetes)
                        ├── smartmart-backend (3 replicas)
                        │       ↑ scrape /actuator/prometheus
                        ├── mysql (1 pod + PVC)
                        ├── prometheus
                        └── grafana
```

---

## 📁 Project Structure

```
smartmart-devops/
├── backend/                        # Spring Boot Application (Java 17)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/smartmart/
│   │   │   │   ├── SmartMartApplication.java
│   │   │   │   ├── config/         # Security, Metrics, DataInit
│   │   │   │   ├── controller/     # Web + REST controllers
│   │   │   │   ├── dto/            # Request/Response DTOs
│   │   │   │   ├── model/          # JPA Entities (User, Product, Order, OrderItem)
│   │   │   │   ├── repository/     # Spring Data JPA Repositories
│   │   │   │   ├── security/       # CustomUserDetailsService
│   │   │   │   └── service/        # Business Logic
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       ├── application-test.yml
│   │   │       └── templates/      # Thymeleaf HTML templates
│   │   └── test/                   # Unit + Integration Tests
│   ├── Dockerfile                  # Multi-stage build
│   └── pom.xml
│
├── database/
│   └── init.sql                    # MySQL schema + views + stored procedures
│
├── k8s/                            # Kubernetes manifests (production-grade)
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secrets.yaml
│   ├── 03-mysql.yaml               # MySQL with PVC
│   ├── 04-app-deployment.yaml      # 3 replicas + HPA + anti-affinity
│   ├── 05-ingress.yaml             # NGINX Ingress + NetworkPolicy
│   └── 06-monitoring.yaml          # Prometheus + Grafana in K8s
│
├── jenkins/
│   └── Jenkinsfile                 # Full 9-stage declarative pipeline
│
├── monitoring/
│   ├── prometheus.yml              # Prometheus scrape config
│   └── grafana/
│       ├── dashboards/             # Pre-built dashboard JSON
│       └── provisioning/           # Auto-provisioning config
│
├── scripts/
│   └── setup-ec2.sh               # One-click EC2 setup
│
├── docker-compose.yml              # Local dev stack
└── README.md
```

---

## 🚀 Quick Start Guide

### Step 1: Launch EC2 Instance

1. Go to AWS Console → EC2 → Launch Instance
2. Choose: **Amazon Linux 2023 AMI**
3. Instance type: **t3.medium** (minimum) or **t3.large** (recommended)
4. Storage: **30GB SSD (gp3)**
5. Security Group — open these ports:

| Port  | Protocol | Source    | Purpose            |
|-------|----------|-----------|--------------------|
| 22    | TCP      | Your IP   | SSH                |
| 8080  | TCP      | 0.0.0.0/0 | SmartMart App      |
| 8090  | TCP      | Your IP   | Jenkins            |
| 9090  | TCP      | Your IP   | Prometheus         |
| 3000  | TCP      | Your IP   | Grafana            |
| 30080 | TCP      | 0.0.0.0/0 | K8s NodePort App   |
| 30090 | TCP      | Your IP   | K8s Prometheus     |
| 30030 | TCP      | Your IP   | K8s Grafana        |

### Step 2: Connect & Clone Project

```bash
# SSH into EC2
ssh -i your-key.pem ec2-user@<EC2-PUBLIC-IP>

# Clone the project
git clone https://github.com/YOUR_USERNAME/smartmart-devops.git
cd smartmart-devops
```

### Step 3: Run Setup Script (One-Command Install)

```bash
sudo bash scripts/setup-ec2.sh
```

This installs: Java 17 · Maven 3.9 · Docker CE · kubectl · Minikube · Jenkins · Helm

```bash
# After installation — log out and back in for docker group
exit
ssh -i your-key.pem ec2-user@<EC2-PUBLIC-IP>
```

---

## 🐳 Option A: Docker Compose (Local Dev)

```bash
cd ~/smartmart-devops

# Build the backend image
docker build -t smartmart-backend:latest ./backend/

# Start full stack (App + MySQL + Prometheus + Grafana)
docker compose up -d

# Check status
docker compose ps

# View logs
docker compose logs -f backend

# Access
# App:        http://<EC2-IP>:8080
# Prometheus: http://<EC2-IP>:9090
# Grafana:    http://<EC2-IP>:3000  (admin / smartmart_grafana_2024)
```

**Demo Credentials:**
- Admin: `admin@smartmart.com` / `Admin@123`
- Customer: `customer@smartmart.com` / `Customer@123`

---

## ☸️ Option B: Kubernetes (Minikube)

### 1. Update Docker image name

Edit `k8s/04-app-deployment.yaml` and replace:
```yaml
image: YOUR_DOCKERHUB_USERNAME/smartmart-backend:latest
```

### 2. Build & push image

```bash
# Login to Docker Hub
docker login

# Build & push
cd ~/smartmart-devops
docker build -t YOUR_USERNAME/smartmart-backend:latest ./backend/
docker push YOUR_USERNAME/smartmart-backend:latest
```

### 3. Create Kubernetes secrets

```bash
kubectl apply -f k8s/00-namespace.yaml

# Create secrets properly (replace values)
kubectl create secret generic smartmart-secrets \
  --from-literal=DB_USER=smartmart \
  --from-literal=DB_PASSWORD=smartmart123 \
  --from-literal=MYSQL_ROOT_PASSWORD=root@smartmart2024 \
  --from-literal=GRAFANA_PASSWORD=smartmart_grafana_2024 \
  -n smartmart
```

### 4. Deploy everything

```bash
# One-command deploy
smartmart-k8s-deploy

# OR manually step by step:
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secrets.yaml
kubectl apply -f k8s/03-mysql.yaml
kubectl apply -f k8s/04-app-deployment.yaml
kubectl apply -f k8s/05-ingress.yaml
kubectl apply -f k8s/06-monitoring.yaml
```

### 5. Verify & Access

```bash
# Check pods
kubectl get pods -n smartmart -w

# Get Minikube IP
MINIKUBE_IP=$(minikube ip)

# Access
echo "App:        http://$MINIKUBE_IP:30080"
echo "Prometheus: http://$MINIKUBE_IP:30090"
echo "Grafana:    http://$MINIKUBE_IP:30030"

# Or use port-forward
kubectl port-forward svc/smartmart-service 8080:80 -n smartmart &
```

---

## 🔧 Jenkins CI/CD Setup

### 1. Access Jenkins

```bash
# Get initial password
sudo cat /var/lib/jenkins/secrets/initialAdminPassword

# Access Jenkins at: http://<EC2-IP>:8090
```

### 2. Configure Jenkins Credentials

Navigate to: Jenkins → Manage Jenkins → Credentials → System → Global

Add these credentials:
| ID | Type | Description |
|----|------|-------------|
| `dockerhub-credentials` | Username/Password | Docker Hub login |
| `dockerhub-username` | Secret text | Your Docker Hub username |
| `kubeconfig` | Secret file | Upload `~/.kube/config` from EC2 |

### 3. Create Pipeline Job

1. New Item → Pipeline
2. Pipeline → Definition: **Pipeline script from SCM**
3. SCM: **Git** | Repository URL: your GitHub repo
4. Script Path: `jenkins/Jenkinsfile`
5. Build Now!

### 4. Pipeline Stages

```
📥 Git Checkout
    ↓
🔍 Code Compile
    ↓
🧪 Unit Tests
    ↓
📦 Maven Package (JAR)
    ↓
🐳 Docker Build (multi-stage)
    ↓
🔒 Security Scan (Trivy, if installed)
    ↓
📤 Docker Push (Docker Hub)
    ↓
☸️  Kubernetes Deploy (kubectl set image + rollout)
    ↓
✅ Health Check (/actuator/health)
```

---

## 📊 Monitoring Setup

### Prometheus

Access: `http://<EC2-IP>:9090`

Key queries:
```promql
# HTTP request rate
sum(rate(http_server_requests_seconds_count{application="smartmart-backend"}[1m]))

# Response time P95
histogram_quantile(0.95, sum by (uri, le) (rate(http_server_requests_seconds_bucket[2m])))

# JVM Heap usage
jvm_memory_used_bytes{area="heap"} / 1024 / 1024

# Orders per minute
rate(smartmart_orders_placed_total[1m]) * 60

# DB connection pool
hikaricp_connections_active
```

### Grafana

Access: `http://<EC2-IP>:3000`
Login: `admin` / `smartmart_grafana_2024`

The SmartMart dashboard auto-provisions and shows:
- Application Status (UP/DOWN)
- HTTP Requests/sec per endpoint
- Response Time P50/P95/P99
- JVM Heap & Thread metrics
- HikariCP DB connection pool
- Business metrics: Orders, Registrations, Product views
- Error rates (4xx/5xx)

---

## 🔍 REST API Endpoints

```bash
BASE_URL="http://<EC2-IP>:8080"

# Public API
GET  $BASE_URL/api/public/products
GET  $BASE_URL/api/public/products/{id}
GET  $BASE_URL/api/public/products/search?q=apple
GET  $BASE_URL/api/public/categories
GET  $BASE_URL/api/public/health

# Actuator
GET  $BASE_URL/actuator/health
GET  $BASE_URL/actuator/prometheus
GET  $BASE_URL/actuator/info
GET  $BASE_URL/actuator/metrics

# Web UI
GET  $BASE_URL/              # Home
GET  $BASE_URL/login         # Login
GET  $BASE_URL/register      # Register
GET  $BASE_URL/products      # Product catalog
GET  $BASE_URL/cart          # Shopping cart
GET  $BASE_URL/orders        # My orders
GET  $BASE_URL/admin/dashboard  # Admin dashboard (ADMIN role only)
```

---

## 🛠️ Essential kubectl Commands

```bash
# ---- Namespace management ----
kubectl get all -n smartmart
kubectl get pods -n smartmart -o wide
kubectl get svc -n smartmart
kubectl get events -n smartmart --sort-by='.lastTimestamp'

# ---- Pod management ----
kubectl describe pod <pod-name> -n smartmart
kubectl logs <pod-name> -n smartmart -f
kubectl logs <pod-name> -n smartmart --previous   # crashed container
kubectl exec -it <pod-name> -n smartmart -- /bin/sh

# ---- Deployment management ----
kubectl rollout status deployment/smartmart-backend -n smartmart
kubectl rollout history deployment/smartmart-backend -n smartmart
kubectl rollout undo deployment/smartmart-backend -n smartmart  # ROLLBACK

# ---- Scaling ----
kubectl scale deployment smartmart-backend --replicas=5 -n smartmart

# ---- Config updates ----
kubectl set image deployment/smartmart-backend \
    smartmart-backend=YOUR_USER/smartmart-backend:v2 -n smartmart

# ---- Resource usage ----
kubectl top pods -n smartmart
kubectl top nodes

# ---- Port forwarding ----
kubectl port-forward svc/smartmart-service 8080:80 -n smartmart
kubectl port-forward svc/prometheus-service 9090:9090 -n smartmart
kubectl port-forward svc/grafana-service 3000:3000 -n smartmart

# ---- Debug MySQL ----
kubectl exec -it $(kubectl get pod -l app=mysql -n smartmart -o jsonpath='{.items[0].metadata.name}') \
    -n smartmart -- mysql -u smartmart -psmartmart123 smartmartdb
```

---

## 🚨 Interview: Production Troubleshooting Scenarios

### Scenario 1: Pod CrashLoopBackOff

```bash
# Step 1: Identify the crash
kubectl get pods -n smartmart
# NAME                                READY   STATUS             RESTARTS
# smartmart-backend-xxxx-yyyy         0/1     CrashLoopBackOff   5

# Step 2: Check logs from crashed container
kubectl logs smartmart-backend-xxxx-yyyy -n smartmart --previous

# Step 3: Describe for events
kubectl describe pod smartmart-backend-xxxx-yyyy -n smartmart

# Common causes & fixes:
# - OOMKilled: increase memory limits in deployment YAML
# - DB connection failed: check mysql-service is running, verify secrets
# - Port conflict: check containerPort matches application.yml
# - Bad image: kubectl set image deployment/smartmart-backend smartmart-backend=old-tag -n smartmart
```

### Scenario 2: High CPU Alert

```bash
# Step 1: Identify high-CPU pod
kubectl top pods -n smartmart

# Step 2: Check Prometheus for CPU metrics
# Query: process_cpu_usage{application="smartmart-backend"}

# Step 3: Check thread dumps
kubectl exec -it <pod-name> -n smartmart -- \
    kill -3 $(pgrep -f smartmart-backend.jar)
kubectl logs <pod-name> -n smartmart | grep -A 100 "Full thread dump"

# Step 4: Scale horizontally
kubectl scale deployment smartmart-backend --replicas=6 -n smartmart

# Step 5: Check HPA status
kubectl get hpa -n smartmart
kubectl describe hpa smartmart-hpa -n smartmart
```

### Scenario 3: Database Down

```bash
# Step 1: Check MySQL pod
kubectl get pods -l app=mysql -n smartmart
kubectl logs -l app=mysql -n smartmart

# Step 2: Test MySQL connectivity from backend pod
kubectl exec -it <backend-pod> -n smartmart -- \
    nc -zv mysql-service 3306

# Step 3: Connect directly to MySQL
kubectl exec -it <mysql-pod> -n smartmart -- \
    mysql -u root -p$(kubectl get secret smartmart-secrets -n smartmart \
    -o jsonpath='{.data.MYSQL_ROOT_PASSWORD}' | base64 --decode) \
    -e "SHOW STATUS LIKE 'Connections%'; SHOW PROCESSLIST;"

# Step 4: Check PVC
kubectl get pvc -n smartmart
kubectl describe pvc mysql-pvc -n smartmart

# Step 5: If MySQL pod is deleted, recreate (data safe in PVC)
kubectl delete pod <mysql-pod> -n smartmart
# Kubernetes auto-recreates it with PVC attached
```

### Scenario 4: Jenkins Pipeline Failure

```bash
# Common failures and fixes:

# 1. Docker build fails — check Dockerfile, ensure base image exists
# 2. Tests fail — check test logs, fix failing tests first
# 3. Docker push fails — verify dockerhub-credentials in Jenkins
# 4. kubectl deploy fails — verify kubeconfig credential, check connectivity:
kubectl cluster-info
kubectl get nodes

# 5. Health check fails — check pod readiness
kubectl get pods -n smartmart
kubectl describe pod <pod> -n smartmart | grep -A 10 "Conditions"

# Re-trigger Jenkins build:
# Jenkins UI → Your Job → Build Now
# Or via CLI:
curl -X POST http://admin:TOKEN@localhost:8090/job/smartmart-pipeline/build
```

### Scenario 5: Application Returns 500 Error

```bash
# Step 1: Check application logs
kubectl logs -l app=smartmart-backend -n smartmart --since=10m | grep -E "ERROR|Exception"

# Step 2: Check HTTP error metrics in Prometheus
# Query: sum(rate(http_server_requests_seconds_count{status="500"}[5m]))

# Step 3: Get specific endpoint error
kubectl logs -l app=smartmart-backend -n smartmart | grep -A 20 "500"

# Step 4: Check DB connections (common cause)
# Query: hikaricp_connections_pending > 0

# Step 5: Test endpoint directly
kubectl port-forward svc/smartmart-service 8080:80 -n smartmart &
curl -v http://localhost:8080/actuator/health
curl -v http://localhost:8080/api/public/products

# Step 6: Rolling restart to clear state
kubectl rollout restart deployment/smartmart-backend -n smartmart
kubectl rollout status deployment/smartmart-backend -n smartmart
```

### Scenario 6: High Memory / OOMKilled

```bash
# Step 1: Check if OOMKilled
kubectl describe pod <pod> -n smartmart | grep -A 5 "OOMKilled"

# Step 2: Check JVM heap in Grafana/Prometheus
# Query: jvm_memory_used_bytes{area="heap"} / jvm_memory_max_bytes{area="heap"}

# Step 3: Trigger GC dump (if pod is still running)
kubectl exec <pod> -n smartmart -- \
    jcmd 1 VM.gc

# Step 4: Increase memory limits temporarily
kubectl set resources deployment/smartmart-backend \
    --limits=memory=1Gi -n smartmart

# Step 5: Long-term fix: tune JVM in configmap
# -Xms256m -Xmx768m -XX:MaxMetaspaceSize=256m
```

---

## 📋 Tech Stack Summary

| Layer | Technology | Version |
|-------|-----------|---------|
| Language | Java | 17 (LTS) |
| Framework | Spring Boot | 3.2.0 |
| Build | Maven | 3.9.5 |
| Frontend | Thymeleaf + Bootstrap 5 | - |
| Database | MySQL | 8.0 |
| Security | Spring Security | 6.x |
| Metrics | Micrometer + Prometheus | - |
| Containerization | Docker + Compose | - |
| Orchestration | Kubernetes (Minikube) | 1.29+ |
| CI/CD | Jenkins | LTS |
| Monitoring | Prometheus | 2.48 |
| Dashboards | Grafana | 10.2 |
| Cloud | AWS EC2 | Amazon Linux 2023 |

---

## 🧹 Teardown

```bash
# Docker Compose
docker compose down -v

# Kubernetes
kubectl delete namespace smartmart

# Minikube
minikube stop
minikube delete
```

---

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/amazing-feature`
3. Commit: `git commit -m 'feat: Add amazing feature'`
4. Push: `git push origin feature/amazing-feature`
5. Open a Pull Request

---

*Built for learning, interviews, and production. Star ⭐ if helpful!*
