variable "name_prefix" {
  type = string
}

variable "kms_key_arn" {
  type = string
}

variable "service_names" {
  type = list(string)
}

variable "log_retention_days" {
  type    = number
  default = 14
}

variable "alb_arn_suffix" {
  type = string
}

variable "rds_identifier" {
  type = string
}

variable "alert_email" {
  description = "Optional email for CloudWatch alarm notifications."
  type        = string
  default     = ""
}
