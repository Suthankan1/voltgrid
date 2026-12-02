locals {
  name_prefix = "${var.project_name}-${var.environment}"

  idp_https_prefix_list_enabled = length(var.idp_https_egress_cidrs) > 0

  # Plan-only Kafka TLS / prod profile wiring. Default broker-absent (no MSK):
  # do not inject SPRING_PROFILES_ACTIVE or Kafka security protocol until a real
  # bootstrap is supplied. Enabling the flag also requires prod JWT/JWKS/service
  # identity secrets (still OPEN) — this local only gates Kafka SSL + prod flip.
  managed_kafka_env = var.managed_kafka_broker_present ? [
    {
      name  = "SPRING_PROFILES_ACTIVE"
      value = "prod"
    },
    {
      name  = "SPRING_KAFKA_BOOTSTRAP_SERVERS"
      value = var.kafka_bootstrap_servers
    },
    {
      name  = "SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL"
      value = var.kafka_security_protocol
    },
  ] : []

  common_tags = {
    Project     = "VoltGrid"
    Environment = var.environment
    ManagedBy   = "Terraform"
  }
}