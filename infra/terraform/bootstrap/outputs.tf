output "state_bucket_name" {
  description = "Name of the S3 bucket for Terraform remote state."
  value       = aws_s3_bucket.tf_state.bucket
}

output "state_kms_key_arn" {
  description = "KMS key ARN encrypting Terraform remote state."
  value       = aws_kms_key.tf_state.arn
}

output "github_actions_role_arn" {
  description = "IAM role ARN for GitHub Actions OIDC (if configured)."
  value       = var.github_repository != "" ? aws_iam_role.github_actions[0].arn : null
}
