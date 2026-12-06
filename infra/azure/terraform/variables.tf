variable "subscription_id" {
  description = "ID de l'abonnement Azure (passe par TF_VAR_subscription_id)"
  type        = string
}

variable "location" {
  type    = string
  default = "francecentral"
}

variable "resource_group_name" {
  type    = string
  default = "rg-cooplogistics-data"
}

variable "storage_account_name" {
  type    = string
  default = "stcooplogisticsdata"
}

variable "data_factory_name" {
  type    = string
  default = "adf-cooplogistics"
}

variable "key_vault_name" {
  type    = string
  default = "kv-cooplogistics"
}

variable "tags" {
  type = map(string)
  default = {
    projet = "CoopLogistics"
    equipe = "azure-data-flow"
  }
}
