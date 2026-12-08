resource "aws_mq_broker" "rabbitmq" {
  broker_name        = "${var.name_prefix}-rabbitmq"
  engine_type        = "RabbitMQ"
  engine_version     = "3.13"
  host_instance_type = var.host_instance_type
  deployment_mode    = var.deployment_mode

  publicly_accessible        = false
  auto_minor_version_upgrade = true
  subnet_ids                 = var.deployment_mode == "CLUSTER_MULTI_AZ" ? var.private_app_subnet_ids : [var.private_app_subnet_ids[0]]
  security_groups            = [var.mq_sg_id]

  encryption_options {
    kms_key_id        = var.kms_key_arn
    use_aws_owned_key = false
  }

  logs {
    general = true
  }

  user {
    username = var.rabbitmq_username
    password = var.rabbitmq_password
  }

  tags = {
    Name = "${var.name_prefix}-rabbitmq"
  }
}
