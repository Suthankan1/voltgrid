locals {
  name_prefix = "${var.project_name}-${var.environment}"

  idp_https_prefix_list_enabled = length(var.idp_https_egress_cidrs) > 0

  common_tags = {
    Project     = "VoltGrid"
    Environment = var.environment
    ManagedBy   = "Terraform"
  }
}