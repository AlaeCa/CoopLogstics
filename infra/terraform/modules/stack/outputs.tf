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
