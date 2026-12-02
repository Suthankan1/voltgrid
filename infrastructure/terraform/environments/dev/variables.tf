variable "aws_region" {
  description = "AWS region used for the VoltGrid development environment."
  type        = string
  default     = "ap-southeast-1"
}

variable "environment" {
  description = "Deployment environment name."
  type        = string
  default     = "dev"

  validation {
    condition = contains(
      [
        "dev",
        "staging",
        "prod"
      ],
      var.environment
    )

    error_message = "environment must be dev, staging, or prod."
  }
}

variable "project_name" {
  description = "Project name used when naming AWS resources."
  type        = string
  default     = "voltgrid"
}

variable "vpc_cidr" {
  description = "IPv4 CIDR block for the VoltGrid VPC."
  type        = string
  default     = "10.20.0.0/16"
}

variable "authorization_image_tag" {
  description = "Immutable ECR image tag deployed by the Authorization Service task definition."
  type        = string

  default = "bd698ad89cb3e92c81b4308f296af1662eab08a9"
}

variable "authorization_token_hmac_key" {
  description = "HMAC secret key for authorization token hashing."
  type        = string
  default     = ""
  sensitive   = true
}

variable "acm_certificate_arn" {
  description = "ACM certificate ARN for the public HTTPS listener, issued in aws_region."
  type        = string
  nullable    = false

  validation {
    condition = (
      can(regex("^arn:[a-z0-9-]+:acm:[a-z0-9-]+:[0-9]{12}:certificate/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$", var.acm_certificate_arn)) &&
      try(split(":", var.acm_certificate_arn)[3], "") == var.aws_region
    )
    error_message = "Provide an ACM certificate ARN for the configured AWS region."
  }
}

variable "station_image_tag" {
  description = "Immutable ECR image tag deployed by the Station Service task definition."
  type        = string

  default = "289000de57ff695af034fc10e278a545e3587569"
}

variable "operations_image_tag" {
  description = "Immutable ECR image tag deployed by the Operations Service task definition."
  type        = string

  default = "bd698ad89cb3e92c81b4308f296af1662eab08a9"
}

variable "services_desired_count" {
  description = "Desired ECS task count for each VoltGrid backend service in the dev environment."
  type        = number
  default     = 1

  validation {
    condition     = contains([0, 1], var.services_desired_count)
    error_message = "services_desired_count must be either 0 or 1 in the dev environment."
  }
}

variable "postgres_ssl_mode" {
  description = "PostgreSQL SSL mode for backend database connectivity with certificate and hostname verification."
  type        = string
  default     = "verify-full"

  validation {
    condition     = var.postgres_ssl_mode == "verify-full"
    error_message = "PostgreSQL connections must use verify-full."
  }
}

variable "idp_https_egress_cidrs" {
  description = <<-EOT
    IPv4 CIDR blocks for IdP/JWKS HTTPS egress (Station + Operations :443).
    When non-empty, Terraform creates a managed prefix list and replaces the
    temporary 0.0.0.0/0 HTTPS egress rules (removing AVD-AWS-0104 ignores).
    Leave empty only for local/dev plan-only until real IdP ranges are known.
  EOT
  type        = list(string)
  default     = []

  validation {
    condition = alltrue([
      for cidr in var.idp_https_egress_cidrs : can(cidrnetmask(cidr))
    ])
    error_message = "idp_https_egress_cidrs entries must be valid IPv4 CIDR blocks."
  }
}

variable "managed_kafka_broker_present" {
  description = <<-EOT
    Set true only when a real non-plaintext Kafka/MSK bootstrap is available.
    Default false: no aws_msk_* resources in this environment — do not invent
    brokers or CIDRs. When false, ECS tasks must not inject prod Kafka TLS env.
  EOT
  type        = bool
  default     = false
}

variable "kafka_bootstrap_servers" {
  description = <<-EOT
    Comma-separated Kafka bootstrap servers for ECS tasks. Must stay empty while
    managed_kafka_broker_present is false (no guessed hostnames). Required and
    non-empty only when the broker flag is true.
  EOT
  type        = string
  default     = ""

  validation {
    condition = (
      var.managed_kafka_broker_present
      ? length(trimspace(var.kafka_bootstrap_servers)) > 0
      : length(trimspace(var.kafka_bootstrap_servers)) == 0
    )
    error_message = "Set kafka_bootstrap_servers only when managed_kafka_broker_present is true; otherwise leave it empty (no guessed brokers)."
  }
}

variable "kafka_security_protocol" {
  description = "Kafka security protocol for ECS tasks when a broker is present. SSL or SASL_SSL only — never PLAINTEXT."
  type        = string
  default     = "SASL_SSL"

  validation {
    condition     = contains(["SSL", "SASL_SSL"], var.kafka_security_protocol)
    error_message = "kafka_security_protocol must be SSL or SASL_SSL (PLAINTEXT is forbidden)."
  }
}