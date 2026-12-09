output "bucket_name" {
  value = aws_s3_bucket.backoffice.id
}

output "cloudfront_distribution_id" {
  value = aws_cloudfront_distribution.backoffice.id
}

output "backoffice_url" {
  value = var.acm_certificate_arn != "" && var.domain_name != "" ? "https://app.${var.domain_name}" : "https://${aws_cloudfront_distribution.backoffice.domain_name}"
}

output "cloudfront_domain_name" {
  value = aws_cloudfront_distribution.backoffice.domain_name
}
