variable "name_prefix" {
  type = string
}

variable "service_names" {
  description = "List of backend service names to create ECR repositories for."
  type        = list(string)
}

variable "kms_key_arn" {
  type = string
}
