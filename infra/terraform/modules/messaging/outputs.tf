output "broker_id" {
  value = aws_mq_broker.rabbitmq.id
}

output "amqps_endpoint" {
  description = "AMQPS endpoint URL (amqps://host:5671) for RabbitMQ."
  value       = try(aws_mq_broker.rabbitmq.instances[0].endpoints[0], "")
}
