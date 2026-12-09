variable "name_prefix" {
  type = string
}

variable "domain_name" {
  description = "Base domain name (e.g., cooplogistics.com). Backoffice will be served at app.<domain_name>."
  type        = string
  default     = ""
}

variable "hosted_zone_id" {
  description = "Route 53 Hosted Zone ID for domain_name."
  type        = string
  default     = ""
}

variable "acm_certificate_arn" {
  description = "Optional us-east-1 ACM certificate ARN for app.<domain_name> on CloudFront."
  type        = string
  default     = ""
}

variable "price_class" {
  description = "CloudFront distribution price class."
  type        = string
  default     = "PriceClass_100"
}

variable "force_destroy" {
  description = "Allow destroying S3 bucket even when populated (dev only)."
  type        = bool
  default     = false
}

variable "api_origin_domain" {
  description = "DNS de l'ALB : si renseigné, CloudFront sert aussi l'API et Keycloak (même origine HTTPS que le backoffice)"
  type        = string
  default     = ""
}
