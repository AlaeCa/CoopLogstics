# CoopLogistics Backend AWS Infrastructure (Terraform)

This directory provisions the **AWS backend infrastructure** for CoopLogistics using **ECS Fargate**, **Amazon RDS PostgreSQL 17**, **ElastiCache Redis 7**, **Amazon MQ (RabbitMQ)**, **Amazon S3**, **ECR**, **Secrets Manager**, **CloudWatch**, **ALB**, **WAFv2**, **ACM**, and **Route 53**.

## Directory Structure

- `bootstrap/`: One-time setup for the encrypted S3 Terraform state bucket (uses Terraform `>= 1.10` native `use_lockfile = true`) and optional GitHub Actions OIDC role.
- `modules/`: Reusable Terraform modules (`networking`, `security`, `secrets`, `data`, `messaging`, `registry`, `edge`, `observability`, `compute`, `stack`).
- `environments/dev/`: Cost-optimized environment (1 NAT GW, Single-AZ RDS/Redis/MQ, 1 Fargate task per service).
- `environments/prod/`: High-availability environment across 2 AZs (`eu-west-3a`, `eu-west-3b`) with 2 NAT Gateways, Multi-AZ RDS & RabbitMQ, 2-node Redis, and ECS autoscaling.

## Quick Start

1. **Bootstrap Remote State (one-time):**
   ```bash
   cd infra/terraform/bootstrap
   terraform init
   terraform apply -var="state_bucket_name=cooplogistics-tf-state-<account-id>"
   ```

2. **Deploy `dev` or `prod`:**
   ```bash
   cd infra/terraform/environments/dev
   cp terraform.tfvars.example terraform.tfvars
   terraform init -backend-config="bucket=cooplogistics-tf-state-<account-id>"
   terraform plan
   terraform apply
   ```

3. **Initialize PostgreSQL Schemas & PostGIS (after first RDS apply):**
   Connect to RDS from a bastion/ECS Exec session and create the schemas used by the services:
   ```sql
   CREATE EXTENSION IF NOT EXISTS postgis;
   CREATE SCHEMA IF NOT EXISTS "order";
   CREATE SCHEMA IF NOT EXISTS fleet;
   CREATE SCHEMA IF NOT EXISTS routing;
   CREATE SCHEMA IF NOT EXISTS delivery;
   CREATE SCHEMA IF NOT EXISTS keycloak;
   ```
