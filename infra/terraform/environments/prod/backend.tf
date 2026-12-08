terraform {
  backend "s3" {
    # Configure bucket via -backend-config="bucket=<your-state-bucket>"
    key          = "prod/terraform.tfstate"
    region       = "eu-west-3"
    encrypt      = true
    use_lockfile = true
  }
}
