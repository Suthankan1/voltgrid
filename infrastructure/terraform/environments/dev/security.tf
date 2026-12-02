resource "aws_security_group" "alb" {
  name        = "${local.name_prefix}-alb-sg"
  description = "Controls traffic for the VoltGrid application load balancer."
  vpc_id      = aws_vpc.main.id

  tags = {
    Name = "${local.name_prefix}-alb-sg"
  }
}

resource "aws_security_group" "station" {
  name        = "${local.name_prefix}-station-sg"
  description = "Controls traffic for the VoltGrid Station Service."
  vpc_id      = aws_vpc.main.id

  tags = {
    Name = "${local.name_prefix}-station-sg"
  }
}

resource "aws_security_group" "authorization" {
  name        = "${local.name_prefix}-authorization-sg"
  description = "Controls traffic for the VoltGrid Authorization Service."
  vpc_id      = aws_vpc.main.id

  tags = {
    Name = "${local.name_prefix}-authorization-sg"
  }
}

resource "aws_security_group" "operations" {
  name        = "${local.name_prefix}-operations-sg"
  description = "Controls traffic for the VoltGrid Operations Service."
  vpc_id      = aws_vpc.main.id

  tags = {
    Name = "${local.name_prefix}-operations-sg"
  }
}


# ---------------------------------------------------------------------------
# Application Load Balancer
# ---------------------------------------------------------------------------

resource "aws_vpc_security_group_ingress_rule" "alb_https" {
  security_group_id = aws_security_group.alb.id

  description = "Allow public HTTPS traffic."

  cidr_ipv4   = "0.0.0.0/0"
  from_port   = 443
  to_port     = 443
  ip_protocol = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "alb_to_station" {
  security_group_id = aws_security_group.alb.id

  description = "Allow ALB traffic to Station Service."

  referenced_security_group_id = aws_security_group.station.id
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "alb_to_operations" {
  security_group_id = aws_security_group.alb.id

  description = "Allow ALB traffic to Operations Service."

  referenced_security_group_id = aws_security_group.operations.id
  from_port                    = 8081
  to_port                      = 8081
  ip_protocol                  = "tcp"
}


# ---------------------------------------------------------------------------
# Station Service
# ---------------------------------------------------------------------------

resource "aws_vpc_security_group_ingress_rule" "station_from_alb" {
  security_group_id = aws_security_group.station.id

  description = "Allow Station Service traffic only from the ALB."

  referenced_security_group_id = aws_security_group.alb.id
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "station_to_station_db" {
  security_group_id = aws_security_group.station.id

  description = "Allow Station Service PostgreSQL traffic to its database."

  referenced_security_group_id = aws_security_group.station_db.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "station_to_authorization" {
  security_group_id = aws_security_group.station.id

  description = "Allow Station Service gRPC calls to Authorization Service."

  referenced_security_group_id = aws_security_group.authorization.id
  from_port                    = 9090
  to_port                      = 9090
  ip_protocol                  = "tcp"
}

# IdP/JWKS HTTPS egress: prefer managed prefix list when CIDRs are supplied.
resource "aws_ec2_managed_prefix_list" "idp_https" {
  count = local.idp_https_prefix_list_enabled ? 1 : 0

  name           = "${local.name_prefix}-idp-https"
  address_family = "IPv4"
  max_entries    = max(length(var.idp_https_egress_cidrs), 1)

  dynamic "entry" {
    for_each = toset(var.idp_https_egress_cidrs)
    content {
      cidr        = entry.value
      description = "IdP / JWKS HTTPS egress"
    }
  }

  tags = {
    Name = "${local.name_prefix}-idp-https"
  }
}

resource "aws_vpc_security_group_egress_rule" "station_https_prefix_list" {
  count = local.idp_https_prefix_list_enabled ? 1 : 0

  security_group_id = aws_security_group.station.id

  description = "Allow Station Service HTTPS to IdP/JWKS prefix list only."

  prefix_list_id = aws_ec2_managed_prefix_list.idp_https[0].id
  from_port      = 443
  to_port        = 443
  ip_protocol    = "tcp"
}

# Temporary wide HTTPS egress until IdP CIDRs are configured (see vg-206/07).
#trivy:ignore:AVD-AWS-0104
resource "aws_vpc_security_group_egress_rule" "station_https" {
  count = local.idp_https_prefix_list_enabled ? 0 : 1

  security_group_id = aws_security_group.station.id

  description = "Allow Station Service HTTPS for JWKS and upstream TLS endpoints."

  cidr_ipv4   = "0.0.0.0/0"
  from_port   = 443
  to_port     = 443
  ip_protocol = "tcp"
}


# ---------------------------------------------------------------------------
# Authorization Service
# ---------------------------------------------------------------------------

resource "aws_vpc_security_group_ingress_rule" "authorization_from_station" {
  security_group_id = aws_security_group.authorization.id

  description = "Allow gRPC authorization requests only from Station Service."

  referenced_security_group_id = aws_security_group.station.id
  from_port                    = 9090
  to_port                      = 9090
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "authorization_to_authorization_db" {
  security_group_id = aws_security_group.authorization.id

  description = "Allow Authorization Service PostgreSQL traffic to its database."

  referenced_security_group_id = aws_security_group.authorization_db.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}


# ---------------------------------------------------------------------------
# Operations Service
# ---------------------------------------------------------------------------

resource "aws_vpc_security_group_ingress_rule" "operations_from_alb" {
  security_group_id = aws_security_group.operations.id

  description = "Allow Operations Service traffic only from the ALB."

  referenced_security_group_id = aws_security_group.alb.id
  from_port                    = 8081
  to_port                      = 8081
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "operations_to_operations_db" {
  security_group_id = aws_security_group.operations.id

  description = "Allow Operations Service PostgreSQL traffic to its database."

  referenced_security_group_id = aws_security_group.operations_db.id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "operations_to_station" {
  security_group_id = aws_security_group.operations.id

  description = "Allow Operations Service calls to Station operator APIs."

  referenced_security_group_id = aws_security_group.station.id
  from_port                    = 8080
  to_port                      = 8080
  ip_protocol                  = "tcp"
}

resource "aws_vpc_security_group_egress_rule" "operations_https_prefix_list" {
  count = local.idp_https_prefix_list_enabled ? 1 : 0

  security_group_id = aws_security_group.operations.id

  description = "Allow Operations Service HTTPS to IdP/JWKS prefix list only."

  prefix_list_id = aws_ec2_managed_prefix_list.idp_https[0].id
  from_port      = 443
  to_port        = 443
  ip_protocol    = "tcp"
}

# Temporary wide HTTPS egress until IdP CIDRs are configured (see vg-206/07).
#trivy:ignore:AVD-AWS-0104
resource "aws_vpc_security_group_egress_rule" "operations_https" {
  count = local.idp_https_prefix_list_enabled ? 0 : 1

  security_group_id = aws_security_group.operations.id

  description = "Allow Operations Service HTTPS for JWKS and upstream TLS endpoints."

  cidr_ipv4   = "0.0.0.0/0"
  from_port   = 443
  to_port     = 443
  ip_protocol = "tcp"
}