locals {
  app_fqdn = var.domain_name != "" ? "app.${var.domain_name}" : ""
}

resource "aws_s3_bucket" "backoffice" {
  bucket_prefix = "${var.name_prefix}-backoffice-"
  force_destroy = var.force_destroy

  tags = {
    Name = "${var.name_prefix}-backoffice"
  }
}

resource "aws_s3_bucket_public_access_block" "backoffice" {
  bucket = aws_s3_bucket.backoffice.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "backoffice" {
  bucket = aws_s3_bucket.backoffice.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

resource "aws_cloudfront_origin_access_control" "backoffice" {
  name                              = "${var.name_prefix}-backoffice-oac"
  description                       = "OAC for CoopLogistics React backoffice S3 bucket"
  origin_access_control_origin_type = "s3"
  signing_behavior                  = "always"
  signing_protocol                  = "sigv4"
}

# Routage SPA : les chemins sans extension renvoient index.html.
# Remplace les custom_error_response qui s'appliqueraient aussi aux erreurs de l'API.
resource "aws_cloudfront_function" "spa_rewrite" {
  name    = "${var.name_prefix}-spa-rewrite"
  runtime = "cloudfront-js-2.0"
  comment = "Reecrit les routes React vers /index.html"
  publish = true
  code    = <<-EOT
    function handler(event) {
      var request = event.request;
      var uri = request.uri;
      if (uri !== '/' && uri.indexOf('.') === -1) {
        request.uri = '/index.html';
      }
      return request;
    }
  EOT
}

locals {
  api_paths = var.api_origin_domain != "" ? ["/api/*", "/deliveries", "/deliveries/*", "/realms/*", "/resources/*"] : []
}

resource "aws_cloudfront_distribution" "backoffice" {
  enabled             = true
  is_ipv6_enabled     = true
  default_root_object = "index.html"
  comment             = "${var.name_prefix} React Backoffice"
  price_class         = var.price_class

  aliases = var.acm_certificate_arn != "" && local.app_fqdn != "" ? [local.app_fqdn] : []

  origin {
    domain_name              = aws_s3_bucket.backoffice.bucket_regional_domain_name
    origin_id                = "s3-backoffice"
    origin_access_control_id = aws_cloudfront_origin_access_control.backoffice.id
  }

  dynamic "origin" {
    for_each = var.api_origin_domain != "" ? [1] : []
    content {
      domain_name = var.api_origin_domain
      origin_id   = "alb-api"

      custom_origin_config {
        http_port              = 80
        https_port             = 443
        origin_protocol_policy = "http-only" # pas de domaine en dev : l'ALB n'a qu'un listener HTTP
        origin_ssl_protocols   = ["TLSv1.2"]
      }
    }
  }

  # API, livraisons et Keycloak : jamais mis en cache, tous les en-tetes transmis (Authorization, cookies)
  dynamic "ordered_cache_behavior" {
    for_each = local.api_paths
    content {
      path_pattern           = ordered_cache_behavior.value
      target_origin_id       = "alb-api"
      allowed_methods        = ["DELETE", "GET", "HEAD", "OPTIONS", "PATCH", "POST", "PUT"]
      cached_methods         = ["GET", "HEAD"]
      viewer_protocol_policy = "redirect-to-https"
      compress               = true

      forwarded_values {
        query_string = true
        headers      = ["*"]
        cookies {
          forward = "all"
        }
      }

      min_ttl     = 0
      default_ttl = 0
      max_ttl     = 0
    }
  }

  default_cache_behavior {
    allowed_methods        = ["GET", "HEAD", "OPTIONS"]
    cached_methods         = ["GET", "HEAD"]
    target_origin_id       = "s3-backoffice"
    viewer_protocol_policy = "redirect-to-https"
    compress               = true

    forwarded_values {
      query_string = false
      cookies {
        forward = "none"
      }
    }

    min_ttl     = 0
    default_ttl = 3600
    max_ttl     = 86400

    function_association {
      event_type   = "viewer-request"
      function_arn = aws_cloudfront_function.spa_rewrite.arn
    }
  }

  restrictions {
    geo_restriction {
      restriction_type = "none"
    }
  }

  viewer_certificate {
    cloudfront_default_certificate = var.acm_certificate_arn == ""
    acm_certificate_arn            = var.acm_certificate_arn != "" ? var.acm_certificate_arn : null
    ssl_support_method             = var.acm_certificate_arn != "" ? "sni-only" : null
    minimum_protocol_version       = var.acm_certificate_arn != "" ? "TLSv1.2_2021" : "TLSv1"
  }

  tags = {
    Name = "${var.name_prefix}-backoffice-cdn"
  }
}

resource "aws_s3_bucket_policy" "backoffice" {
  bucket = aws_s3_bucket.backoffice.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "AllowCloudFrontServicePrincipalReadOnly"
        Effect    = "Allow"
        Principal = { Service = "cloudfront.amazonaws.com" }
        Action    = "s3:GetObject"
        Resource  = "${aws_s3_bucket.backoffice.arn}/*"
        Condition = {
          StringEquals = {
            "AWS:SourceArn" = aws_cloudfront_distribution.backoffice.arn
          }
        }
      }
    ]
  })
}

resource "aws_route53_record" "backoffice" {
  count = var.domain_name != "" && var.hosted_zone_id != "" ? 1 : 0

  zone_id = var.hosted_zone_id
  name    = local.app_fqdn
  type    = "A"

  alias {
    name                   = aws_cloudfront_distribution.backoffice.domain_name
    zone_id                = aws_cloudfront_distribution.backoffice.hosted_zone_id
    evaluate_target_health = false
  }
}
