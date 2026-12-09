variable "aws_region" {
  description = "AWS region where the Terraform remote state bucket is hosted."
  type        = string
  default     = "eu-west-3"
}

variable "project_name" {
  description = "Project identifier used for resource naming and tagging."
  type        = string
  default     = "cooplogistics"
}

variable "state_bucket_name" {
  description = "Globally unique S3 bucket name for Terraform remote state."
  type        = string
}

variable "github_repository_ids" {
  description = "Repository with immutable IDs as sent in GitHub's OIDC sub claim, e.g. 'owner@123/repo@456' (empty to disable)."
  type        = string
  default     = ""
}

variable "github_repository" {
  description = "GitHub repository in 'owner/repo' format allowed to assume the CI/CD OIDC role."
  type        = string
  default     = ""
}
