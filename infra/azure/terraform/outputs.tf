output "blob_endpoint" {
  value = azurerm_storage_account.blob.primary_blob_endpoint
}

output "adf_principal_id" {
  value = azurerm_data_factory.adf.identity[0].principal_id
}

output "key_vault_uri" {
  value = azurerm_key_vault.kv.vault_uri
}
