variable "aws_region" {
  type    = string
  default = "eu-west-3"
}

variable "domain_name" {
  type    = string
  default = ""
}

variable "hosted_zone_id" {
  type    = string
  default = ""
}

variable "image_tag" {
  type    = string
  default = "latest"
}

variable "alert_email" {
  type    = string
  default = ""
}

variable "existing_vpc_id" {
  description = "Existing AWS VPC ID to verify and deploy into (leave empty to create a new VPC)."
  type        = string
  default     = ""
}

variable "existing_public_subnet_ids" {
  type    = list(string)
  default = []
}

variable "existing_private_app_subnet_ids" {
  type    = list(string)
  default = []
}

variable "existing_private_db_subnet_ids" {
  type    = list(string)
  default = []
}
