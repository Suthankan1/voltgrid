import { HelpView } from "@/components/help/help-view";
import { getSession } from "@/lib/auth";
import { getComplaintSupportStatus } from "@/lib/complaint-support-api";

export const dynamic = "force-dynamic";

export default async function HelpPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const complaintStatus = await getComplaintSupportStatus(organizationId);
  return (
    <HelpView organizationId={organizationId} complaintStatus={complaintStatus} />
  );
}
