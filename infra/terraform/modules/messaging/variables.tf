variable "name_prefix" {
  type = string
}

variable "kms_key_arn" {
  type = string
}

variable "private_app_subnet_ids" {
  type = list(string)
}

variable "mq_sg_id" {
  type = string
}

variable "rabbitmq_username" {
  type      = string
  sensitive = true
}

variable "rabbitmq_password" {
  type      = string
  sensitive = true
}

variable "host_instance_type" {
  type    = string
  default = "mq.t3.micro"
}

variable "deployment_mode" {
  type    = string
  default = "SINGLE_INSTANCE"
  validation {
    condition     = contains(["SINGLE_INSTANCE", "CLUSTER_MULTI_AZ"], var.deployment_mode)
    error_message = "deployment_mode must be SINGLE_INSTANCE or CLUSTER_MULTI_AZ."
  }
}
