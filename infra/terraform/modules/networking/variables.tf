variable "name_prefix" {
  description = "Prefix for resource naming (e.g., cooplogistics-dev)."
  type        = string
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "azs" {
  description = "List of exactly 2 Availability Zones."
  type        = list(string)
  validation {
    condition     = length(var.azs) == 2
    error_message = "Exactly 2 Availability Zones must be provided."
  }
}

variable "single_nat_gateway" {
  description = "Use a single NAT Gateway (cost-saving for dev) or one per AZ (HA for prod)."
  type        = bool
  default     = true
}
