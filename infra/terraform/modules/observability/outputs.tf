output "log_group_names" {
  value = { for k, v in aws_cloudwatch_log_group.services : k => v.name }
}

output "sns_alerts_topic_arn" {
  value = aws_sns_topic.alerts.arn
}
