#!/bin/bash
# ================================================================
# SmartMart - AWS EC2 Amazon Linux 2023 Full Setup Script
# Usage: curl -fsSL https://raw.githubusercontent.com/YOUR_REPO/main/scripts/setup-ec2.sh | sudo bash
# Or:    sudo bash scripts/setup-ec2.sh
# ================================================================

set -euo pipefail
trap 'echo -e "\033[0;31m❌ ERROR at line $LINENO. Exit: $?\033[0m"; exit 1' ERR

# ---- Colors ----
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'
BLUE='\033[0;34m'; CYAN='\033[0;36m'; NC='\033[0m'

log()     { echo -e "${GREEN}[$(date '+%H:%M:%S')] ✅ $1${NC}"; }
warn()    { echo -e "${YELLOW}[$(date '+%H:%M:%S')] ⚠️  $1${NC}"; }
info()    { echo -e "${CYAN}[$(date '+%H:%M:%S')] ℹ️  $1${NC}"; }
error()   { echo -e "${RED}[$(date '+%H:%M:%S')] ❌ $1${NC}"; exit 1; }
section() { echo -e "\n${BLUE}================================================================\n  $1\n================================================================${NC}"; }

# ---- Validation ----
[[ $EUID -ne 0 ]] && error "Run as root: sudo bash $0"
[ -f /etc/os-release ] && source /etc/os-release
[[ "${ID:-}" != "amzn" ]] && warn "Not Amazon Linux — some commands may differ"

CURRENT_USER="${SUDO_USER:-ec2-user}"
HOME_DIR=$(eval echo "~${CURRENT_USER}")

section "🛒 SmartMart EC2 Setup — $(date)"
info "Target user: $CURRENT_USER | Home: $HOME_DIR"

# ================================================================
# 1. System Update & Base Tools
# ================================================================
section "1️⃣  System Update"
dnf update -y -q
dnf install -y -q \
    curl wget git tar unzip vim nano bash-completion \
    nc net-tools htop tree jq openssl procps
log "Base packages installed"

# ================================================================
# 2. Java 17 (Amazon Corretto)
# ================================================================
section "2️⃣  Java 17"
dnf install -y java-17-amazon-corretto-headless

cat > /etc/profile.d/java-home.sh << 'JAVAEOF'
export JAVA_HOME=$(readlink -f /usr/bin/java | sed "s:bin/java::")
export PATH=$JAVA_HOME/bin:$PATH
JAVAEOF
source /etc/profile.d/java-home.sh
log "Java: $(java -version 2>&1 | head -1)"

# ================================================================
# 3. Maven 3.9
# ================================================================
section "3️⃣  Maven 3.9"
MAVEN_VERSION="3.9.5"
if [ ! -d "/opt/maven" ]; then
    wget -q "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
         -O /tmp/maven.tar.gz
    tar -xzf /tmp/maven.tar.gz -C /opt/
    mv "/opt/apache-maven-${MAVEN_VERSION}" /opt/maven
    rm /tmp/maven.tar.gz
fi
cat > /etc/profile.d/maven.sh << 'MVNEOF'
export M2_HOME=/opt/maven
export MAVEN_HOME=/opt/maven
export PATH=$M2_HOME/bin:$PATH
MVNEOF
export PATH=/opt/maven/bin:$PATH
log "Maven: $(mvn --version | head -1)"

# ================================================================
# 4. Docker CE
# ================================================================
section "4️⃣  Docker CE"
if ! command -v docker &>/dev/null; then
    dnf install -y docker
    systemctl enable docker
    systemctl start docker
fi

# Add user to docker group
usermod -aG docker "$CURRENT_USER" 2>/dev/null || true

# Docker daemon config (resource limits)
mkdir -p /etc/docker
cat > /etc/docker/daemon.json << 'DOCKEREOF'
{
  "log-driver": "json-file",
  "log-opts": {
    "max-size": "100m",
    "max-file": "3"
  },
  "storage-driver": "overlay2",
  "default-ulimits": {
    "nofile": {
      "Name": "nofile",
      "Hard": 64000,
      "Soft": 64000
    }
  }
}
DOCKEREOF
systemctl restart docker
log "Docker: $(docker --version)"

# Docker Compose v2
COMPOSE_VERSION="2.23.3"
if ! docker compose version &>/dev/null; then
    mkdir -p /usr/local/lib/docker/cli-plugins
    curl -sL "https://github.com/docker/compose/releases/download/v${COMPOSE_VERSION}/docker-compose-linux-x86_64" \
         -o /usr/local/lib/docker/cli-plugins/docker-compose
    chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
fi
log "Docker Compose: $(docker compose version)"

# ================================================================
# 5. kubectl
# ================================================================
section "5️⃣  kubectl"
KUBECTL_VERSION=$(curl -sL https://dl.k8s.io/release/stable.txt 2>/dev/null || echo "v1.29.0")
if ! command -v kubectl &>/dev/null; then
    curl -sLO "https://dl.k8s.io/release/${KUBECTL_VERSION}/bin/linux/amd64/kubectl"
    install -o root -g root -m 0755 kubectl /usr/local/bin/kubectl
    rm kubectl
fi
# kubectl auto-completion
kubectl completion bash > /etc/bash_completion.d/kubectl
echo 'alias k=kubectl' >> /etc/profile.d/kubectl.sh
echo 'complete -o default -F __start_kubectl k' >> /etc/profile.d/kubectl.sh
log "kubectl: $(kubectl version --client --short 2>/dev/null || kubectl version --client)"

# ================================================================
# 6. Minikube
# ================================================================
section "6️⃣  Minikube"
if ! command -v minikube &>/dev/null; then
    curl -sLO "https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64"
    install minikube-linux-amd64 /usr/local/bin/minikube
    rm minikube-linux-amd64
fi
log "Minikube: $(minikube version --short)"

# ================================================================
# 7. Jenkins
# ================================================================
section "7️⃣  Jenkins LTS"
if ! command -v jenkins &>/dev/null; then
    wget -O /etc/yum.repos.d/jenkins.repo \
        https://pkg.jenkins.io/redhat-stable/jenkins.repo
    rpm --import https://pkg.jenkins.io/redhat-stable/jenkins.io-2023.key
    dnf install -y jenkins
fi

# Configure Jenkins port (change from 8080 to 8090 to avoid app conflict)
sed -i 's/JENKINS_PORT=8080/JENKINS_PORT=8090/' /etc/sysconfig/jenkins 2>/dev/null || true
mkdir -p /etc/systemd/system/jenkins.service.d
cat > /etc/systemd/system/jenkins.service.d/override.conf << 'JENKINSEOF'
[Service]
Environment="JENKINS_PORT=8090"
Environment="JAVA_ARGS=-Djava.awt.headless=true -Xmx512m"
JENKINSEOF

systemctl daemon-reload
systemctl enable jenkins
systemctl start jenkins || warn "Jenkins failed to start immediately — check: journalctl -u jenkins"
log "Jenkins installed (port 8090)"

# ================================================================
# 8. Helm
# ================================================================
section "8️⃣  Helm v3"
if ! command -v helm &>/dev/null; then
    curl -fsSL https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3 | bash
fi
log "Helm: $(helm version --short)"

# ================================================================
# 9. Minikube Start & Kubernetes Setup
# ================================================================
section "9️⃣  Start Minikube"
sudo -u "$CURRENT_USER" bash << MINIKUBEEOF
export HOME=$HOME_DIR
minikube start \
    --driver=docker \
    --cpus=2 \
    --memory=3800mb \
    --disk-size=20g \
    --kubernetes-version=stable \
    --addons=ingress,metrics-server,dashboard \
    --embed-certs=true \
    --wait=all || {
        echo "Minikube start failed, trying again..."
        minikube delete 2>/dev/null || true
        minikube start --driver=docker --cpus=2 --memory=3800mb --disk-size=20g --embed-certs=true
    }
MINIKUBEEOF

log "Minikube started. Status:"
sudo -u "$CURRENT_USER" HOME=$HOME_DIR minikube status || true

# ================================================================
# 10. Apply Kubernetes Namespace
# ================================================================
section "🔟  K8s Namespace Setup"
if [ -f /home/${CURRENT_USER}/smartmart-devops/k8s/00-namespace.yaml ]; then
    sudo -u "$CURRENT_USER" HOME=$HOME_DIR kubectl apply \
        -f /home/${CURRENT_USER}/smartmart-devops/k8s/00-namespace.yaml
fi

# ================================================================
# 11. Open Firewall Ports
# ================================================================
section "🔥 Firewall Rules"
# Allow key ports (configure EC2 Security Group too!)
for port in 8080 8090 3306 9090 3000 30080 30090 30030; do
    firewall-cmd --add-port=${port}/tcp --permanent 2>/dev/null || true
done
firewall-cmd --reload 2>/dev/null || warn "firewalld not running — configure EC2 security group manually"
log "Firewall ports configured"

# ================================================================
# 12. Create helper scripts
# ================================================================
section "🛠️  Helper Scripts"

cat > /usr/local/bin/smartmart-start << 'STARTEOF'
#!/bin/bash
echo "🚀 Starting SmartMart stack..."
cd ~/smartmart-devops
docker compose up -d
echo "✅ Started! Access at: http://$(curl -s http://169.254.169.254/latest/meta-data/public-ipv4 2>/dev/null):8080"
STARTEOF
chmod +x /usr/local/bin/smartmart-start

cat > /usr/local/bin/smartmart-status << 'STATUSEOF'
#!/bin/bash
echo "=== Docker Compose ==="
cd ~/smartmart-devops && docker compose ps
echo ""
echo "=== Kubernetes Pods ==="
kubectl get pods -n smartmart 2>/dev/null || echo "Kubernetes not configured"
STATUSEOF
chmod +x /usr/local/bin/smartmart-status

cat > /usr/local/bin/smartmart-k8s-deploy << 'K8SEOF'
#!/bin/bash
set -e
echo "☸️  Deploying SmartMart to Kubernetes..."
cd ~/smartmart-devops
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secrets.yaml
kubectl apply -f k8s/03-mysql.yaml
kubectl apply -f k8s/04-app-deployment.yaml
kubectl apply -f k8s/05-ingress.yaml
kubectl apply -f k8s/06-monitoring.yaml
echo ""
echo "=== Deployment Status ==="
kubectl get pods -n smartmart
echo ""
echo "=== Services ==="
kubectl get svc -n smartmart
echo ""
MINIKUBE_IP=$(minikube ip)
echo "🌐 Access SmartMart at: http://${MINIKUBE_IP}:30080"
echo "📊 Prometheus at: http://${MINIKUBE_IP}:30090"
echo "📈 Grafana at: http://${MINIKUBE_IP}:30030 (admin/smartmart_grafana_2024)"
K8SEOF
chmod +x /usr/local/bin/smartmart-k8s-deploy

# ================================================================
# Final Summary
# ================================================================
section "🎉 SETUP COMPLETE!"
PUBLIC_IP=$(curl -s http://169.254.169.254/latest/meta-data/public-ipv4 2>/dev/null || echo "YOUR_EC2_IP")
JENKINS_PW=$(cat /var/lib/jenkins/secrets/initialAdminPassword 2>/dev/null || echo "Check: sudo cat /var/lib/jenkins/secrets/initialAdminPassword")

echo -e "${GREEN}"
cat << SUMMARY
╔══════════════════════════════════════════════════════════════════╗
║              ✅  SmartMart EC2 Setup Complete!                  ║
╠══════════════════════════════════════════════════════════════════╣
║  INSTALLED:                                                      ║
║  ✅ Java 17 (Amazon Corretto)                                   ║
║  ✅ Maven 3.9                                                    ║
║  ✅ Docker CE + Compose v2                                      ║
║  ✅ kubectl                                                      ║
║  ✅ Minikube (running with Docker driver)                       ║
║  ✅ Jenkins LTS                                                  ║
║  ✅ Helm v3                                                      ║
╠══════════════════════════════════════════════════════════════════╣
║  ACCESS:                                                         ║
║  SmartMart App:  http://${PUBLIC_IP}:8080          ║
║  Jenkins:        http://${PUBLIC_IP}:8090          ║
║  Prometheus:     http://${PUBLIC_IP}:9090          ║
║  Grafana:        http://${PUBLIC_IP}:3000          ║
╠══════════════════════════════════════════════════════════════════╣
║  JENKINS INITIAL PASSWORD:                                       ║
║  ${JENKINS_PW}
╠══════════════════════════════════════════════════════════════════╣
║  NEXT STEPS:                                                     ║
║  1. Log out & back in (for docker group)                        ║
║  2. cd ~/smartmart-devops                                        ║
║  3. docker compose up -d     (local dev)                        ║
║  4. smartmart-k8s-deploy     (kubernetes)                       ║
╚══════════════════════════════════════════════════════════════════╝
SUMMARY
echo -e "${NC}"

# Save info to file
cat > /home/${CURRENT_USER}/SETUP_INFO.txt << INFOEOF
SmartMart EC2 Setup Info - $(date)
===================================
Public IP: ${PUBLIC_IP}
Jenkins URL: http://${PUBLIC_IP}:8090
Jenkins Admin Password: ${JENKINS_PW}
App URL (Docker): http://${PUBLIC_IP}:8080
App URL (Minikube): http://$(sudo -u "$CURRENT_USER" HOME=$HOME_DIR minikube ip 2>/dev/null || echo "RUN: minikube ip"):30080
Prometheus: http://${PUBLIC_IP}:9090
Grafana: http://${PUBLIC_IP}:3000 (admin/smartmart_grafana_2024)
INFOEOF
chown ${CURRENT_USER}:${CURRENT_USER} /home/${CURRENT_USER}/SETUP_INFO.txt
log "Setup info saved to ~/SETUP_INFO.txt"
log "⚠️  IMPORTANT: Log out and back in for docker group changes to take effect"
