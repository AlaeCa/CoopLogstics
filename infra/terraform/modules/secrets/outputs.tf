output "kms_key_arn" {
  value = aws_kms_key.main.arn
}

output "rds_master_username" {
  value     = "cooplogistics_admin"
  sensitive = true
}

output "rds_master_password" {
  value     = random_password.rds_master.result
  sensitive = true
}

output "rds_secret_arn" {
  value = aws_secretsmanager_secret.rds_credentials.arn
}

output "rabbitmq_username" {
  value     = "cooplogistics_mq"
  sensitive = true
}

output "rabbitmq_password" {
  value     = random_password.rabbitmq.result
  sensitive = true
}

output "rabbitmq_secret_arn" {
  value = aws_secretsmanager_secret.rabbitmq_credentials.arn
}

output "keycloak_secret_arn" {
  value = aws_secretsmanager_secret.keycloak_admin.arn
}

output "external_integrations_secret_arn" {
  value = aws_secretsmanager_secret.external_integrations.arn
}
