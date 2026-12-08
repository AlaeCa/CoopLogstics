module "cooplogistics" {
  source = "../../modules/stack"

  environment = "prod"
  aws_region  = var.aws_region
  azs         = ["eu-west-3a", "eu-west-3b"]

  single_nat_gateway              = false
  existing_vpc_id                 = var.existing_vpc_id
  existing_public_subnet_ids      = var.existing_public_subnet_ids
  existing_private_app_subnet_ids = var.existing_private_app_subnet_ids
  existing_private_db_subnet_ids  = var.existing_private_db_subnet_ids
  domain_name                     = var.domain_name
  hosted_zone_id                  = var.hosted_zone_id
  rds_instance_class              = "db.t4g.medium"
  rds_allocated_storage           = 50
  rds_multi_az                    = true
  redis_node_type                 = "cache.t4g.small"
  redis_num_cache_clusters        = 2
  mq_instance_type                = "mq.m5.large"
  mq_deployment_mode              = "CLUSTER_MULTI_AZ"
  deletion_protection             = true
  log_retention_days              = 30
  alert_email                     = var.alert_email
  image_tag                       = var.image_tag
  desired_count                   = 2
  max_count                       = 6
}
