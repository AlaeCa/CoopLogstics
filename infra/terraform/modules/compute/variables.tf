variable "name_prefix" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "private_app_subnet_ids" {
  type = list(string)
}

variable "ecs_tasks_sg_id" {
  type = string
}

variable "ecs_task_execution_role_arn" {
  type = string
}

variable "ecs_task_role_arn" {
  type = string
}

variable "log_group_names" {
  type = map(string)
}

variable "services" {
  description = "Map of ECS Fargate service definitions."
  type = map(object({
    image            = string
    port             = number
    cpu              = number
    memory           = number
    desired_count    = number
    min_count        = number
    max_count        = number
    target_group_arn = optional(string, null)
    command          = optional(list(string), null)
    environment      = optional(map(string), {})
    secrets          = optional(map(string), {})
  }))
}
