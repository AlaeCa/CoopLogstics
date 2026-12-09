data "aws_region" "current" {}

# -----------------------------------------------------------------------------
# ECS Cluster & Private DNS Namespace (for Eureka, Config Server, Internal HTTP)
# -----------------------------------------------------------------------------
resource "aws_ecs_cluster" "main" {
  name = "${var.name_prefix}-cluster"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }

  tags = {
    Name = "${var.name_prefix}-cluster"
  }
}

resource "aws_service_discovery_private_dns_namespace" "main" {
  name        = "cooplogistics.local"
  description = "Private DNS namespace for CoopLogistics internal service discovery"
  vpc         = var.vpc_id
}

resource "aws_service_discovery_service" "services" {
  for_each = var.services

  name = each.key

  dns_config {
    namespace_id = aws_service_discovery_private_dns_namespace.main.id

    dns_records {
      ttl  = 10
      type = "A"
    }

    routing_policy = "MULTIVALUE"
  }

  health_check_custom_config {
    failure_threshold = 1
  }
}

# -----------------------------------------------------------------------------
# ECS Task Definitions & Services (all 11 backend services + OTel)
# -----------------------------------------------------------------------------
resource "aws_ecs_task_definition" "services" {
  for_each = var.services

  family                   = "${var.name_prefix}-${each.key}"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = each.value.cpu
  memory                   = each.value.memory
  execution_role_arn       = var.ecs_task_execution_role_arn
  task_role_arn            = var.ecs_task_role_arn

  container_definitions = jsonencode([
    merge(
      {
        name      = each.key
        image     = each.value.image
        essential = true

        portMappings = concat(
          [
            {
              containerPort = each.value.port
              hostPort      = each.value.port
              protocol      = "tcp"
            }
          ],
          each.key == "keycloak" ? [
            {
              containerPort = 9000
              hostPort      = 9000
              protocol      = "tcp"
            }
          ] : [],
          each.key == "jaeger-otel" ? [
            {
              containerPort = 4317
              hostPort      = 4317
              protocol      = "tcp"
            },
            {
              containerPort = 4318
              hostPort      = 4318
              protocol      = "tcp"
            }
          ] : []
        )

        environment = [
          for k, v in each.value.environment : {
            name  = k
            value = v
          }
        ]

        secrets = [
          for k, v in each.value.secrets : {
            name      = k
            valueFrom = v
          }
        ]

        logConfiguration = {
          logDriver = "awslogs"
          options = {
            "awslogs-group"         = var.log_group_names[each.key]
            "awslogs-region"        = data.aws_region.current.name
            "awslogs-stream-prefix" = "ecs"
          }
        }
      },
      each.value.command != null ? { command = each.value.command } : {}
    )
  ])

  tags = {
    Name    = "${var.name_prefix}-${each.key}"
    Service = each.key
  }
}

resource "aws_ecs_service" "services" {
  for_each = var.services

  name            = "${var.name_prefix}-${each.key}"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.services[each.key].arn
  desired_count   = each.value.desired_count
  launch_type     = "FARGATE"

  enable_execute_command = true

  # Laisse le temps de démarrer (premier lancement de Keycloak : 1 à 2 min)
  # avant que les health checks de l'ALB ne puissent arrêter la tâche.
  health_check_grace_period_seconds = each.value.target_group_arn != null ? 300 : null

  # Si les nouvelles tâches ne démarrent pas, ECS revient seul à la version précédente.
  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }

  network_configuration {
    subnets          = var.private_app_subnet_ids
    security_groups  = [var.ecs_tasks_sg_id]
    assign_public_ip = false
  }

  service_registries {
    registry_arn = aws_service_discovery_service.services[each.key].arn
  }

  dynamic "load_balancer" {
    for_each = each.value.target_group_arn != null ? [each.value.target_group_arn] : []
    content {
      target_group_arn = load_balancer.value
      container_name   = each.key
      container_port   = each.value.port
    }
  }

  # task_definition : la CI/CD (backend-deploy.yml) déploie les nouvelles images
  # (tag = SHA du commit) ; sans cet ignore, un terraform apply remettrait l'ancienne.
  lifecycle {
    ignore_changes = [desired_count, task_definition]
  }

  tags = {
    Name    = "${var.name_prefix}-${each.key}"
    Service = each.key
  }
}

# -----------------------------------------------------------------------------
# Application Auto Scaling (CPU target tracking at 70%)
# -----------------------------------------------------------------------------
resource "aws_appautoscaling_target" "services" {
  for_each = { for k, v in var.services : k => v if v.max_count > v.min_count }

  max_capacity       = each.value.max_count
  min_capacity       = each.value.min_count
  resource_id        = "service/${aws_ecs_cluster.main.name}/${aws_ecs_service.services[each.key].name}"
  scalable_dimension = "ecs:service:DesiredCount"
  service_namespace  = "ecs"
}

resource "aws_appautoscaling_policy" "cpu" {
  for_each = aws_appautoscaling_target.services

  name               = "${var.name_prefix}-${each.key}-cpu-scaling"
  policy_type        = "TargetTrackingScaling"
  resource_id        = each.value.resource_id
  scalable_dimension = each.value.scalable_dimension
  service_namespace  = each.value.service_namespace

  target_tracking_scaling_policy_configuration {
    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }
    target_value       = 70.0
    scale_in_cooldown  = 120
    scale_out_cooldown = 60
  }
}
