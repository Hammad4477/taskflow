# Deploying TaskFlow to AWS

Two ways to run TaskFlow on AWS, from simplest to most production-like. Both use the Docker images
that CI pushes to GitHub Container Registry (`ghcr.io/hammad4477/taskflow-backend` and `-frontend`).

## Option 1: one EC2 instance with Docker Compose (cheapest, good for a demo)

1. Launch an EC2 instance (Amazon Linux 2023, `t3.small`), open ports 22 and 80 in its security group.
2. Install Docker and the Compose plugin:
   ```bash
   sudo dnf install -y docker git && sudo systemctl enable --now docker
   sudo mkdir -p /usr/local/lib/docker/cli-plugins
   sudo curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 \
     -o /usr/local/lib/docker/cli-plugins/docker-compose && sudo chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
   ```
3. Clone the repo, set a real secret, and start it on port 80:
   ```bash
   git clone https://github.com/Hammad4477/taskflow.git && cd taskflow
   export JWT_SECRET=$(openssl rand -base64 48)
   sed -i 's/"3000:80"/"80:80"/' docker-compose.yml
   sudo -E docker compose up -d --build
   ```

## Option 2: Amazon EKS + Amazon RDS (production-like)

| Piece | AWS service |
|---|---|
| Kubernetes cluster | Amazon EKS (managed node group, 2 x `t3.medium`) |
| Database | Amazon RDS for PostgreSQL 16 (replaces `k8s/postgres.yaml`) |
| Secrets | AWS Secrets Manager, synced into a Kubernetes Secret |
| Ingress / TLS | AWS Load Balancer Controller (ALB) + ACM certificate |
| Logs and metrics | CloudWatch Container Insights |

Steps:

1. Create the cluster: `eksctl create cluster --name taskflow --region eu-central-1 --nodes 2 --node-type t3.medium`
2. Create an RDS PostgreSQL instance in the same VPC, allow port 5432 from the cluster's security group, and create the `taskflow` database.
3. Point the backend at RDS: in `k8s/backend.yaml` set `DB_URL` to `jdbc:postgresql://<rds-endpoint>:5432/taskflow`, and remove `postgres.yaml` from `k8s/kustomization.yaml`.
4. Create the secret (`k8s/secret.example.yaml` copied to `secret.yaml` with real values), then deploy:
   ```bash
   kubectl apply -f k8s/secret.yaml
   kubectl apply -k k8s/
   ```
5. Install the AWS Load Balancer Controller and change the Ingress to `ingressClassName: alb` with the
   annotations `alb.ingress.kubernetes.io/scheme: internet-facing` and `alb.ingress.kubernetes.io/target-type: ip`.

The backend exposes Spring Boot readiness and liveness probes, so Kubernetes only sends traffic to pods that
are ready and restarts pods that hang. The HorizontalPodAutoscaler scales the backend from 2 to 5 pods at 70% CPU.
