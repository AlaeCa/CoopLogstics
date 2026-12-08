output "api_url" {
  value = module.cooplogistics.api_url
}

output "auth_url" {
  value = module.cooplogistics.auth_url
}

output "ecs_cluster_name" {
  value = module.cooplogistics.ecs_cluster_name
}

output "ecr_repository_urls" {
  value = module.cooplogistics.ecr_repository_urls
}

output "rds_endpoint" {
  value = module.cooplogistics.rds_endpoint
}

output "redis_primary_endpoint" {
  value = module.cooplogistics.redis_primary_endpoint
}

output "pod_bucket_name" {
  value = module.cooplogistics.pod_bucket_name
}

output "backoffice_url" {
  value = module.cooplogistics.backoffice_url
}

output "backoffice_bucket_name" {
  value = module.cooplogistics.backoffice_bucket_name
}

output "backoffice_cloudfront_distribution_id" {
  value = module.cooplogistics.backoffice_cloudfront_distribution_id
}

output "db_init_task_definition_arn" {
  value = module.cooplogistics.db_init_task_definition_arn
}
