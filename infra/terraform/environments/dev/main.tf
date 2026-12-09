module "cooplogistics" {
  source = "../../modules/stack"

  environment = "dev"
  aws_region  = var.aws_region
  azs         = ["eu-west-3a", "eu-west-3b"]

  single_nat_gateway              = true
  existing_vpc_id                 = var.existing_vpc_id
  existing_public_subnet_ids      = var.existing_public_subnet_ids
  existing_private_app_subnet_ids = var.existing_private_app_subnet_ids
  existing_private_db_subnet_ids  = var.existing_private_db_subnet_ids
  domain_name                     = var.domain_name
  hosted_zone_id                  = var.hosted_zone_id
  rds_instance_class              = "db.t4g.micro"
  rds_allocated_storage           = 20
  rds_multi_az                    = false
  redis_node_type                 = "cache.t4g.micro"
  redis_num_cache_clusters        = 1
  mq_instance_type                = "mq.m7g.medium" # mq.t3.micro n'est plus proposé pour RabbitMQ
  mq_deployment_mode              = "SINGLE_INSTANCE"
  deletion_protection             = false
  log_retention_days              = 14
  alert_email                     = var.alert_email
  image_tag                       = var.image_tag
  desired_count                   = 1
  max_count                       = 2
}
