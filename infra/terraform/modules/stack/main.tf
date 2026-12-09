locals {
  name_prefix      = "${var.project_name}-${var.environment}"
  use_existing_vpc = var.existing_vpc_id != ""

  vpc_id = local.use_existing_vpc ? data.aws_vpc.existing[0].id : module.networking[0].vpc_id

  public_subnet_ids = local.use_existing_vpc ? (
    length(var.existing_public_subnet_ids) > 0 ? var.existing_public_subnet_ids : data.aws_subnets.existing_all[0].ids
  ) : module.networking[0].public_subnet_ids

  private_app_subnet_ids = local.use_existing_vpc ? (
    length(var.existing_private_app_subnet_ids) > 0 ? var.existing_private_app_subnet_ids : data.aws_subnets.existing_all[0].ids
  ) : module.networking[0].private_app_subnet_ids

  private_db_subnet_ids = local.use_existing_vpc ? (
    length(var.existing_private_db_subnet_ids) > 0 ? var.existing_private_db_subnet_ids : local.private_app_subnet_ids
  ) : module.networking[0].private_db_subnet_ids

  app_service_names = [
    "api-gateway",
    "discovery",
    "server-config",
    "order-coop-service",
    "chauffeur",
    "vehicule",
    "cost-allocation",
    "tournee",
    "simulation",
    "delivery-service"
  ]

  all_log_services = concat(local.app_service_names, ["keycloak", "jaeger-otel", "db-init"])

  eureka_url        = "http://discovery.cooplogistics.local:8761/eureka/"
  config_server_url = "http://server-config.cooplogistics.local:8888"
  otel_endpoint     = "http://jaeger-otel.cooplogistics.local:4318"
  # Sans domaine, l'adresse publique HTTPS est celle de CloudFront (qui relaie vers l'ALB)
  public_auth_url = var.domain_name == "" ? "https://${module.frontend.cloudfront_domain_name}" : module.edge.auth_url
  keycloak_issuer = "${local.public_auth_url}/realms/cooplogistics"
  redis_url       = "rediss://${module.data.redis_primary_endpoint}:${module.data.redis_port}"
  rds_jdbc_base   = "jdbc:postgresql://${module.data.rds_endpoint}/${module.data.rds_db_name}?sslmode=require"
  rabbitmq_host   = replace(replace(module.messaging.amqps_endpoint, "amqps://", ""), ":5671", "")
}

# -----------------------------------------------------------------------------
# Existing VPC & Subnets Discovery + Verification (when existing_vpc_id is set)
# -----------------------------------------------------------------------------
data "aws_vpc" "existing" {
  count = local.use_existing_vpc ? 1 : 0
  id    = var.existing_vpc_id
}

data "aws_subnets" "existing_all" {
  count = local.use_existing_vpc ? 1 : 0

  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.existing[0].id]
  }
}

data "aws_subnet" "existing_public" {
  for_each = local.use_existing_vpc ? toset(local.public_subnet_ids) : toset([])
  id       = each.value
}

data "aws_subnet" "existing_private_app" {
  for_each = local.use_existing_vpc ? toset(local.private_app_subnet_ids) : toset([])
  id       = each.value
}

check "verify_existing_vpc_dns" {
  assert {
    condition     = local.use_existing_vpc ? (data.aws_vpc.existing[0].enable_dns_support && data.aws_vpc.existing[0].enable_dns_hostnames) : true
    error_message = "Existing VPC must have enable_dns_support and enable_dns_hostnames enabled for Cloud Map, RDS, and Amazon MQ."
  }
}

check "verify_existing_subnets_for_alb_and_mq" {
  assert {
    condition     = !local.use_existing_vpc || length(distinct([for s in data.aws_subnet.existing_public : s.availability_zone])) >= 2
    error_message = "ALB requires at least 2 public subnets in 2 distinct Availability Zones."
  }

  assert {
    condition     = !local.use_existing_vpc || length(local.private_app_subnet_ids) >= (var.mq_deployment_mode == "CLUSTER_MULTI_AZ" ? 2 : 1)
    error_message = "Amazon MQ requires at least 1 private subnet (SINGLE_INSTANCE) or 2 private subnets in distinct AZs (CLUSTER_MULTI_AZ)."
  }
}

module "secrets" {
  source = "../secrets"

  name_prefix = local.name_prefix
}

module "networking" {
  count  = local.use_existing_vpc ? 0 : 1
  source = "../networking"

  name_prefix        = local.name_prefix
  vpc_cidr           = var.vpc_cidr
  azs                = var.azs
  single_nat_gateway = var.single_nat_gateway
}

module "registry" {
  source = "../registry"

  name_prefix   = local.name_prefix
  service_names = local.app_service_names
  kms_key_arn   = module.secrets.kms_key_arn
}

module "data" {
  source = "../data"

  name_prefix              = local.name_prefix
  kms_key_arn              = module.secrets.kms_key_arn
  private_db_subnet_ids    = local.private_db_subnet_ids
  private_app_subnet_ids   = local.private_app_subnet_ids
  rds_sg_id                = module.security.rds_sg_id
  redis_sg_id              = module.security.redis_sg_id
  rds_master_username      = module.secrets.rds_master_username
  rds_master_password      = module.secrets.rds_master_password
  rds_instance_class       = var.rds_instance_class
  rds_allocated_storage    = var.rds_allocated_storage
  rds_multi_az             = var.rds_multi_az
  redis_node_type          = var.redis_node_type
  redis_num_cache_clusters = var.redis_num_cache_clusters
  deletion_protection      = var.deletion_protection
}

module "security" {
  source = "../security"

  name_prefix    = local.name_prefix
  vpc_id         = local.vpc_id
  pod_bucket_arn = module.data.pod_bucket_arn
  kms_key_arn    = module.secrets.kms_key_arn
}

module "messaging" {
  source = "../messaging"

  name_prefix            = local.name_prefix
  kms_key_arn            = module.secrets.kms_key_arn
  private_app_subnet_ids = local.private_app_subnet_ids
  mq_sg_id               = module.security.mq_sg_id
  rabbitmq_username      = module.secrets.rabbitmq_username
  rabbitmq_password      = module.secrets.rabbitmq_password
  host_instance_type     = var.mq_instance_type
  deployment_mode        = var.mq_deployment_mode
}

module "edge" {
  source = "../edge"

  name_prefix            = local.name_prefix
  vpc_id                 = local.vpc_id
  public_subnet_ids      = local.public_subnet_ids
  alb_sg_id              = module.security.alb_sg_id
  domain_name            = var.domain_name
  hosted_zone_id         = var.hosted_zone_id
  enable_shield_advanced = var.enable_shield_advanced
}

module "frontend" {
  source = "../frontend"

  name_prefix         = local.name_prefix
  domain_name         = var.domain_name
  hosted_zone_id      = var.hosted_zone_id
  acm_certificate_arn = var.cloudfront_acm_certificate_arn
  force_destroy       = var.environment != "prod"
  # Sans domaine (dev), CloudFront fournit le HTTPS pour l'API et Keycloak
  api_origin_domain = var.domain_name == "" ? module.edge.alb_dns_name : ""
}

module "observability" {
  source = "../observability"

  name_prefix        = local.name_prefix
  kms_key_arn        = module.secrets.kms_key_arn
  service_names      = local.all_log_services
  log_retention_days = var.log_retention_days
  alb_arn_suffix     = module.edge.alb_arn_suffix
  rds_identifier     = "${local.name_prefix}-postgres"
  alert_email        = var.alert_email
}

module "compute" {
  source = "../compute"

  name_prefix                 = local.name_prefix
  vpc_id                      = local.vpc_id
  private_app_subnet_ids      = local.private_app_subnet_ids
  ecs_tasks_sg_id             = module.security.ecs_tasks_sg_id
  ecs_task_execution_role_arn = module.security.ecs_task_execution_role_arn
  ecs_task_role_arn           = module.security.ecs_task_role_arn
  log_group_names             = module.observability.log_group_names

  services = {
    discovery = {
      image         = "${module.registry.repository_urls["discovery"]}:${var.image_tag}"
      port          = 8761
      cpu           = 512
      memory        = 1024
      desired_count = 1
      min_count     = 1
      max_count     = 1
      environment = {
        PORT = "8761"
      }
    }

    server-config = {
      image         = "${module.registry.repository_urls["server-config"]}:${var.image_tag}"
      port          = 8888
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8888"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
      }
    }

    keycloak = {
      image            = "quay.io/keycloak/keycloak:26.1"
      port             = 8080
      cpu              = 512
      memory           = 1024
      desired_count    = var.desired_count
      min_count        = var.desired_count
      max_count        = var.max_count
      target_group_arn = module.edge.keycloak_target_group_arn
      command          = ["start"] # "--optimized" exige une image pré-construite avec "kc.sh build"
      environment = {
        KC_DB              = "postgres"
        KC_DB_URL          = "${local.rds_jdbc_base}&currentSchema=keycloak"
        KC_HEALTH_ENABLED  = "true"
        KC_HTTP_ENABLED    = "true"
        KC_PROXY_HEADERS   = "xforwarded"
        KC_HOSTNAME_STRICT = "false"
        # URL publique fixe (issuer HTTPS) ; les appels internes gardent leur propre hote
        KC_HOSTNAME                     = local.public_auth_url
        KC_HOSTNAME_BACKCHANNEL_DYNAMIC = "true"
      }
      secrets = {
        KC_DB_USERNAME              = "${module.secrets.rds_secret_arn}:username::"
        KC_DB_PASSWORD              = "${module.secrets.rds_secret_arn}:password::"
        KC_BOOTSTRAP_ADMIN_USERNAME = "${module.secrets.keycloak_secret_arn}:username::"
        KC_BOOTSTRAP_ADMIN_PASSWORD = "${module.secrets.keycloak_secret_arn}:password::"
      }
    }

    api-gateway = {
      image            = "${module.registry.repository_urls["api-gateway"]}:${var.image_tag}"
      port             = 8080
      cpu              = 512
      memory           = 1024
      desired_count    = var.desired_count
      min_count        = var.desired_count
      max_count        = var.max_count
      target_group_arn = module.edge.api_gateway_target_group_arn
      environment = {
        GATEWAY_PORT                              = "8080"
        GATEWAY_BIND                              = "0.0.0.0"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        KEYCLOAK_ISSUER_URI                       = local.keycloak_issuer
        GATEWAY_REDIS_URL                         = local.redis_url
        DELIVERY_INTERNAL_URI                     = "http://delivery-service.cooplogistics.local:8094"
        OTEL_SERVICE_NAME                         = "api-gateway"
        OTEL_EXPORTER_OTLP_ENDPOINT               = local.otel_endpoint
      }
    }

    order-coop-service = {
      image         = "${module.registry.repository_urls["order-coop-service"]}:${var.image_tag}"
      port          = 8084
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8084"
        SPRING_PROFILES_ACTIVE                    = "discovery"
        SERVER_ADDRESS                            = "0.0.0.0" # application.yaml force 127.0.0.1 (usage local)
        ORDER_COOP_HOSTNAME                       = "order-coop-service.cooplogistics.local"
        EUREKA_INSTANCE_PREFER_IP_ADDRESS         = "false" # Eureka annonce le nom Cloud Map, pas 127.0.0.1
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=public" # Cooperative impose schema = "public" : tout le service reste dans public
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "public" # les entités imposent @Table(schema = "public")
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_order_coop"

        SPRING_FLYWAY_BASELINE_VERSION    = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        SPRING_FLYWAY_BASELINE_ON_MIGRATE = "true"
        KEYCLOAK_ISSUER_URI               = local.keycloak_issuer
        SPRING_RABBITMQ_HOST              = local.rabbitmq_host
        SPRING_RABBITMQ_PORT              = "5671"
        SPRING_RABBITMQ_SSL_ENABLED       = "true"
        NOMINATIM_BASE_URL                = var.nominatim_base_url
        OTEL_SERVICE_NAME                 = "order-coop-service"
        OTEL_EXPORTER_OTLP_ENDPOINT       = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
        SPRING_RABBITMQ_USERNAME   = "${module.secrets.rabbitmq_secret_arn}:username::"
        SPRING_RABBITMQ_PASSWORD   = "${module.secrets.rabbitmq_secret_arn}:password::"
      }
    }

    chauffeur = {
      image         = "${module.registry.repository_urls["chauffeur"]}:${var.image_tag}"
      port          = 8081
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8081"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=fleet"
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "fleet"
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_chauffeur"

        SPRING_FLYWAY_BASELINE_VERSION = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        OTEL_SERVICE_NAME              = "chauffeur"
        OTEL_EXPORTER_OTLP_ENDPOINT    = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
      }
    }

    vehicule = {
      image         = "${module.registry.repository_urls["vehicule"]}:${var.image_tag}"
      port          = 8082
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8082"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=fleet"
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "fleet"
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_vehicule"

        SPRING_FLYWAY_BASELINE_VERSION = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        OTEL_SERVICE_NAME              = "vehicule"
        OTEL_EXPORTER_OTLP_ENDPOINT    = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
      }
    }

    cost-allocation = {
      image         = "${module.registry.repository_urls["cost-allocation"]}:${var.image_tag}"
      port          = 8086
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8086"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=routing"
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "routing"
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_cost_allocation"

        SPRING_FLYWAY_BASELINE_VERSION = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        OTEL_SERVICE_NAME              = "cost-allocation"
        OTEL_EXPORTER_OTLP_ENDPOINT    = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
      }
    }

    tournee = {
      image         = "${module.registry.repository_urls["tournee"]}:${var.image_tag}"
      port          = 8083
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8083"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=routing"
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "routing"
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_tournee"

        SPRING_FLYWAY_BASELINE_VERSION = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        SPRING_RABBITMQ_HOST           = local.rabbitmq_host
        SPRING_RABBITMQ_PORT           = "5671"
        SPRING_RABBITMQ_SSL_ENABLED    = "true"
        OSRM_BASE_URL                  = var.osrm_base_url
        OTEL_SERVICE_NAME              = "tournee"
        OTEL_EXPORTER_OTLP_ENDPOINT    = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
        SPRING_RABBITMQ_USERNAME   = "${module.secrets.rabbitmq_secret_arn}:username::"
        SPRING_RABBITMQ_PASSWORD   = "${module.secrets.rabbitmq_secret_arn}:password::"
      }
    }

    simulation = {
      image         = "${module.registry.repository_urls["simulation"]}:${var.image_tag}"
      port          = 8085
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                                      = "8085"
        EUREKA_URL                                = local.eureka_url
        EUREKA_SERVER_URL                         = local.eureka_url # nom attendu par le config-server
        SPRING_CLOUD_INETUTILS_PREFERRED_NETWORKS = "10.0."          # sinon Eureka annonce l'IP link-local 169.254.x de Fargate
        CONFIG_SERVER_URL                         = local.config_server_url
        SPRING_DATASOURCE_URL                     = "${local.rds_jdbc_base}&currentSchema=routing"
        # Flyway dans le schéma du service, avec son propre historique
        SPRING_FLYWAY_DEFAULT_SCHEMA = "routing"
        SPRING_FLYWAY_TABLE          = "flyway_schema_history_simulation"

        SPRING_FLYWAY_BASELINE_VERSION = "0" # schéma partagé non vide : V1 doit quand même s'exécuter
        OSRM_BASE_URL                  = var.osrm_base_url
        OTEL_SERVICE_NAME              = "simulation"
        OTEL_EXPORTER_OTLP_ENDPOINT    = local.otel_endpoint
      }
      secrets = {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.rds_secret_arn}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.rds_secret_arn}:password::"
      }
    }

    delivery-service = {
      image         = "${module.registry.repository_urls["delivery-service"]}:${var.image_tag}"
      port          = 8094
      cpu           = 512
      memory        = 1024
      desired_count = var.desired_count
      min_count     = var.desired_count
      max_count     = var.max_count
      environment = {
        PORT                        = "8094"
        NODE_ENV                    = var.environment == "prod" ? "production" : "development"
        REDIS_URL                   = local.redis_url
        POD_S3_BUCKET               = module.data.pod_bucket_name
        AWS_REGION                  = var.aws_region
        DB_HOST                     = module.data.rds_endpoint
        DB_NAME                     = module.data.rds_db_name
        RABBITMQ_HOST               = local.rabbitmq_host
        JWT_ISSUER                  = local.keycloak_issuer
        JWT_AUDIENCE                = "order-coop-api"
        OTEL_SERVICE_NAME           = "delivery-service"
        OTEL_EXPORTER_OTLP_ENDPOINT = local.otel_endpoint
      }
      secrets = {
        RDS_USER                  = "${module.secrets.rds_secret_arn}:username::"
        RDS_PASSWORD              = "${module.secrets.rds_secret_arn}:password::"
        RABBITMQ_USER             = "${module.secrets.rabbitmq_secret_arn}:username::"
        RABBITMQ_PASSWORD         = "${module.secrets.rabbitmq_secret_arn}:password::"
        FIREBASE_CREDENTIALS_JSON = "${module.secrets.external_integrations_secret_arn}:firebase_fcm_json::"
      }
    }

    jaeger-otel = {
      image         = "jaegertracing/all-in-one:1.62.0"
      port          = 16686
      cpu           = 512
      memory        = 1024
      desired_count = 1
      min_count     = 1
      max_count     = 1
      environment = {
        COLLECTOR_OTLP_ENABLED = "true"
      }
    }
  }
}

# -----------------------------------------------------------------------------
# One-off ECS Task Definition to initialize PostGIS & Service Schemas
# -----------------------------------------------------------------------------
resource "aws_ecs_task_definition" "db_init" {
  family                   = "${local.name_prefix}-db-init"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = 256
  memory                   = 512
  execution_role_arn       = module.security.ecs_task_execution_role_arn
  task_role_arn            = module.security.ecs_task_role_arn

  container_definitions = jsonencode([
    {
      name      = "db-init"
      image     = "postgres:17-alpine"
      essential = true
      command = [
        "sh",
        "-c",
        "PGPASSWORD=\"$RDS_PASSWORD\" psql \"host=$RDS_HOST port=5432 dbname=$RDS_DB user=$RDS_USER sslmode=require\" -c 'CREATE EXTENSION IF NOT EXISTS postgis; CREATE SCHEMA IF NOT EXISTS \"order\"; CREATE SCHEMA IF NOT EXISTS fleet; CREATE SCHEMA IF NOT EXISTS routing; CREATE SCHEMA IF NOT EXISTS delivery; CREATE SCHEMA IF NOT EXISTS keycloak;'"
      ]
      environment = [
        { name = "RDS_HOST", value = module.data.rds_address },
        { name = "RDS_DB", value = module.data.rds_db_name }
      ]
      secrets = [
        { name = "RDS_USER", valueFrom = "${module.secrets.rds_secret_arn}:username::" },
        { name = "RDS_PASSWORD", valueFrom = "${module.secrets.rds_secret_arn}:password::" }
      ]
      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = module.observability.log_group_names["db-init"]
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = "ecs"
        }
      }
    }
  ])

  tags = {
    Name = "${local.name_prefix}-db-init"
  }
}
