import { operatorReturnPath } from "@/lib/routes";

export default async function LoginPage({
  searchParams,
}: {
  searchParams: Promise<{ returnTo?: string | string[] }>;
}) {
  const { returnTo } = await searchParams;
  const destination = operatorReturnPath(typeof returnTo === "string" ? returnTo : null);
  return (
    <main className="mx-auto max-w-lg px-6 py-16">
      <h1 className="text-2xl font-semibold">Sign in to VoltGrid</h1>
      <p className="mt-3">Use your organization’s identity provider to access the operator console.</p>
      <form action="/api/auth/login" method="get" className="mt-6">
        {destination !== "/" && <input type="hidden" name="returnTo" value={destination} />}
        <button className="rounded-md border px-4 py-2 font-semibold" type="submit">
          Continue to sign in
        </button>
      </form>
    </main>
  );
}
