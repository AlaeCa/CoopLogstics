data "aws_caller_identity" "current" {}
data "aws_region" "current" {}

resource "aws_kms_key" "main" {
  description             = "KMS key for ${var.name_prefix} data, secrets, and logs"
  deletion_window_in_days = 30
  enable_key_rotation     = true

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "EnableRootPermissions"
        Effect    = "Allow"
        Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
        Action    = "kms:*"
        Resource  = "*"
      },
      {
        Sid       = "AllowCloudWatchLogs"
        Effect    = "Allow"
        Principal = { Service = "logs.${data.aws_region.current.name}.amazonaws.com" }
        Action = [
          "kms:Encrypt*",
          "kms:Decrypt*",
          "kms:ReEncrypt*",
          "kms:GenerateDataKey*",
          "kms:Describe*"
        ]
        Resource = "*"
        Condition = {
          ArnEquals = {
            "kms:EncryptionContext:aws:logs:arn" = "arn:aws:logs:${data.aws_region.current.name}:${data.aws_caller_identity.current.account_id}:*"
          }
        }
      }
    ]
  })
}

resource "aws_kms_alias" "main" {
  name          = "alias/${var.name_prefix}-main"
  target_key_id = aws_kms_key.main.key_id
}

# -----------------------------------------------------------------------------
# Generated Passwords (never stored in Git)
# -----------------------------------------------------------------------------
resource "random_password" "rds_master" {
  length           = 24
  special          = true
  override_special = "!#$%&*()-_=+[]{}<>:?"
}

resource "random_password" "rabbitmq" {
  length  = 24
  special = false
}

resource "random_password" "keycloak_admin" {
  length  = 24
  special = false
}

# -----------------------------------------------------------------------------
# Secrets Manager Entries
# -----------------------------------------------------------------------------
resource "aws_secretsmanager_secret" "rds_credentials" {
  name       = "${var.name_prefix}/rds/master"
  kms_key_id = aws_kms_key.main.arn
}

resource "aws_secretsmanager_secret_version" "rds_credentials" {
  secret_id = aws_secretsmanager_secret.rds_credentials.id
  secret_string = jsonencode({
    username = "cooplogistics_admin"
    password = random_password.rds_master.result
  })
}

resource "aws_secretsmanager_secret" "rabbitmq_credentials" {
  name       = "${var.name_prefix}/rabbitmq/credentials"
  kms_key_id = aws_kms_key.main.arn
}

resource "aws_secretsmanager_secret_version" "rabbitmq_credentials" {
  secret_id = aws_secretsmanager_secret.rabbitmq_credentials.id
  secret_string = jsonencode({
    username = "cooplogistics_mq"
    password = random_password.rabbitmq.result
  })
}

resource "aws_secretsmanager_secret" "keycloak_admin" {
  name       = "${var.name_prefix}/keycloak/admin"
  kms_key_id = aws_kms_key.main.arn
}

resource "aws_secretsmanager_secret_version" "keycloak_admin" {
  secret_id = aws_secretsmanager_secret.keycloak_admin.id
  secret_string = jsonencode({
    username = "admin"
    password = random_password.keycloak_admin.result
  })
}

resource "aws_secretsmanager_secret" "external_integrations" {
  name        = "${var.name_prefix}/integrations/external"
  description = "Placeholder for Firebase FCM service account JSON and external API keys (populate out-of-band)."
  kms_key_id  = aws_kms_key.main.arn
}

resource "aws_secretsmanager_secret_version" "external_integrations" {
  secret_id = aws_secretsmanager_secret.external_integrations.id
  secret_string = jsonencode({
    firebase_fcm_json = "{}"
  })

  lifecycle {
    ignore_changes = [secret_string]
  }
}
