output "vpc_id" {
  value = local.vpc_id
}

output "api_url" {
  value = module.edge.api_url
}

output "rabbitmq_amqps_endpoint" {
  value = module.messaging.amqps_endpoint
}

output "auth_url" {
  value = module.edge.auth_url
}

output "alb_dns_name" {
  value = module.edge.alb_dns_name
}

output "ecs_cluster_name" {
  value = module.compute.cluster_name
}

output "ecr_repository_urls" {
  value = module.registry.repository_urls
}

output "rds_endpoint" {
  value = module.data.rds_endpoint
}

output "redis_primary_endpoint" {
  value = module.data.redis_primary_endpoint
}

output "pod_bucket_name" {
  value = module.data.pod_bucket_name
}

output "backoffice_url" {
  value = module.frontend.backoffice_url
}

output "backoffice_bucket_name" {
  value = module.frontend.bucket_name
}

output "backoffice_cloudfront_distribution_id" {
  value = module.frontend.cloudfront_distribution_id
}

output "db_init_task_definition_arn" {
  value = aws_ecs_task_definition.db_init.arn
}
