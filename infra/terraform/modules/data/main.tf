# -----------------------------------------------------------------------------
# Amazon RDS PostgreSQL 17 (PostGIS-capable, single DB with service schemas)
# -----------------------------------------------------------------------------
resource "aws_db_subnet_group" "main" {
  name       = "${var.name_prefix}-db-subnet-group"
  subnet_ids = var.private_db_subnet_ids

  tags = {
    Name = "${var.name_prefix}-db-subnet-group"
  }
}

resource "aws_db_parameter_group" "postgres" {
  name   = "${var.name_prefix}-pg17-params"
  family = "postgres17"

  parameter {
    name         = "rds.force_ssl"
    value        = "1"
    apply_method = "pending-reboot" # valeur enregistrée par AWS ; évite une modification à chaque plan
  }
}

resource "aws_db_instance" "postgres" {
  identifier     = "${var.name_prefix}-postgres"
  engine         = "postgres"
  engine_version = "17" # version majeure seule : AWS choisit la mineure disponible (17.2 a été retirée)
  instance_class = var.rds_instance_class

  allocated_storage     = var.rds_allocated_storage
  max_allocated_storage = var.rds_allocated_storage * 5
  storage_type          = "gp3"
  storage_encrypted     = true
  kms_key_id            = var.kms_key_arn

  db_name  = "cooplogistics"
  username = var.rds_master_username
  password = var.rds_master_password

  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [var.rds_sg_id]
  parameter_group_name   = aws_db_parameter_group.postgres.name

  multi_az                  = var.rds_multi_az
  publicly_accessible       = false
  backup_retention_period   = var.rds_multi_az ? 14 : 7
  deletion_protection       = var.deletion_protection
  skip_final_snapshot       = !var.deletion_protection
  final_snapshot_identifier = var.deletion_protection ? "${var.name_prefix}-postgres-final" : null

  enabled_cloudwatch_logs_exports = ["postgresql", "upgrade"]

  tags = {
    Name = "${var.name_prefix}-postgres"
  }
}

# -----------------------------------------------------------------------------
# Amazon ElastiCache Redis (Live GPS + API Gateway Rate Limiting)
# -----------------------------------------------------------------------------
resource "aws_elasticache_subnet_group" "main" {
  name       = "${var.name_prefix}-redis-subnet-group"
  subnet_ids = var.private_app_subnet_ids
}

resource "aws_elasticache_replication_group" "redis" {
  replication_group_id = "${var.name_prefix}-redis"
  description          = "Redis for live GPS tracking and API Gateway rate limiting"

  engine               = "redis"
  engine_version       = "7.1"
  node_type            = var.redis_node_type
  port                 = 6379
  num_cache_clusters   = var.redis_num_cache_clusters
  parameter_group_name = "default.redis7"

  subnet_group_name  = aws_elasticache_subnet_group.main.name
  security_group_ids = [var.redis_sg_id]

  at_rest_encryption_enabled = true
  kms_key_id                 = var.kms_key_arn
  transit_encryption_enabled = true
  automatic_failover_enabled = var.redis_num_cache_clusters > 1
  multi_az_enabled           = var.redis_num_cache_clusters > 1

  tags = {
    Name = "${var.name_prefix}-redis"
  }
}

# -----------------------------------------------------------------------------
# Amazon S3 Bucket for Proof of Delivery (PoD) Photos
# -----------------------------------------------------------------------------
data "aws_caller_identity" "current" {}

resource "aws_s3_bucket" "pod_photos" {
  bucket        = "${var.name_prefix}-pod-photos-${data.aws_caller_identity.current.account_id}"
  force_destroy = !var.deletion_protection

  tags = {
    Name = "${var.name_prefix}-pod-photos"
  }
}

resource "aws_s3_bucket_versioning" "pod_photos" {
  bucket = aws_s3_bucket.pod_photos.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "pod_photos" {
  bucket = aws_s3_bucket.pod_photos.id
  rule {
    apply_server_side_encryption_by_default {
      kms_master_key_id = var.kms_key_arn
      sse_algorithm     = "aws:kms"
    }
  }
}

resource "aws_s3_bucket_public_access_block" "pod_photos" {
  bucket = aws_s3_bucket.pod_photos.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}
