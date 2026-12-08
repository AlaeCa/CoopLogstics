output "alb_dns_name" {
  value = aws_lb.main.dns_name
}

output "alb_arn_suffix" {
  value = aws_lb.main.arn_suffix
}

output "api_gateway_target_group_arn" {
  value = aws_lb_target_group.api_gateway.arn
}

output "keycloak_target_group_arn" {
  value = aws_lb_target_group.keycloak.arn
}

output "api_url" {
  value = local.enable_tls ? "https://${local.api_fqdn}" : "http://${aws_lb.main.dns_name}"
}

output "auth_url" {
  value = local.enable_tls ? "https://${local.auth_fqdn}" : "http://${aws_lb.main.dns_name}"
}
