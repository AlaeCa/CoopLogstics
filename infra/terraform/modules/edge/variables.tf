variable "name_prefix" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "public_subnet_ids" {
  type = list(string)
}

variable "alb_sg_id" {
  type = string
}

variable "domain_name" {
  description = "Base domain name (e.g., cooplogistics.com). Leave empty if using ALB DNS only."
  type        = string
  default     = ""
}

variable "hosted_zone_id" {
  description = "Route 53 Hosted Zone ID for domain_name. Leave empty to skip Route 53 & ACM DNS records."
  type        = string
  default     = ""
}

variable "waf_rate_limit" {
  description = "Max requests per 5-minute window per IP before WAF blocks."
  type        = number
  default     = 2000
}

variable "enable_shield_advanced" {
  description = "Enable AWS Shield Advanced DDoS protection on the ALB (requires AWS Shield Advanced subscription)."
  type        = bool
  default     = false
}
