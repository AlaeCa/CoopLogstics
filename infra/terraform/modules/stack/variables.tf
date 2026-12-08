variable "project_name" {
  type    = string
  default = "cooplogistics"
}

variable "environment" {
  type = string
}

variable "aws_region" {
  type    = string
  default = "eu-west-3"
}

variable "azs" {
  type    = list(string)
  default = ["eu-west-3a", "eu-west-3b"]
}

variable "vpc_cidr" {
  type    = string
  default = "10.0.0.0/16"
}

variable "existing_vpc_id" {
  description = "Existing AWS VPC ID. When set, Terraform verifies and uses this VPC instead of creating a new one."
  type        = string
  default     = ""
}

variable "existing_public_subnet_ids" {
  description = "Existing public subnet IDs (2 AZs) for the ALB when existing_vpc_id is set."
  type        = list(string)
  default     = []
}

variable "existing_private_app_subnet_ids" {
  description = "Existing private app subnet IDs (2 AZs) for ECS, Redis, and Amazon MQ when existing_vpc_id is set."
  type        = list(string)
  default     = []
}

variable "existing_private_db_subnet_ids" {
  description = "Existing private DB subnet IDs (2 AZs) for RDS when existing_vpc_id is set."
  type        = list(string)
  default     = []
}

variable "single_nat_gateway" {
  type    = bool
  default = true
}

variable "domain_name" {
  type    = string
  default = ""
}

variable "hosted_zone_id" {
  type    = string
  default = ""
}

variable "rds_instance_class" {
  type    = string
  default = "db.t4g.micro"
}

variable "rds_allocated_storage" {
  type    = number
  default = 20
}

variable "rds_multi_az" {
  type    = bool
  default = false
}

variable "redis_node_type" {
  type    = string
  default = "cache.t4g.micro"
}

variable "redis_num_cache_clusters" {
  type    = number
  default = 1
}

variable "mq_instance_type" {
  type    = string
  default = "mq.t3.micro"
}

variable "mq_deployment_mode" {
  type    = string
  default = "SINGLE_INSTANCE"
}

variable "deletion_protection" {
  type    = bool
  default = false
}

variable "log_retention_days" {
  type    = number
  default = 14
}

variable "alert_email" {
  type    = string
  default = ""
}

variable "image_tag" {
  description = "Docker image tag (e.g., Git SHA) deployed to ECS."
  type        = string
  default     = "latest"
}

variable "desired_count" {
  description = "Default desired task count per microservice."
  type        = number
  default     = 1
}

variable "max_count" {
  description = "Default max task count per microservice for autoscaling."
  type        = number
  default     = 2
}

variable "enable_shield_advanced" {
  description = "Enable AWS Shield Advanced DDoS protection on the ALB."
  type        = bool
  default     = false
}

variable "cloudfront_acm_certificate_arn" {
  description = "Optional us-east-1 ACM certificate ARN for app.<domain_name> on CloudFront."
  type        = string
  default     = ""
}

variable "osrm_base_url" {
  description = "OSRM routing API base URL used by routing/tournee/simulation services."
  type        = string
  default     = "https://router.project-osrm.org"
}

variable "nominatim_base_url" {
  description = "Nominatim geocoding API base URL used by order-coop-service."
  type        = string
  default     = "https://nominatim.openstreetmap.org"
}
