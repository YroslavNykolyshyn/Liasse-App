import { createClient } from "npm:@supabase/supabase-js@2";

const BUCKET = "book-covers";
const PAGE_SIZE = 100;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

function respond(status: number, body: Record<string, unknown>) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return respond(405, { error: "Method not allowed" });

  const token = req.headers.get("Authorization")?.replace(/^Bearer\s+/i, "");
  if (!token) return respond(401, { error: "Missing token" });

  const admin = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
    { auth: { persistSession: false } },
  );

  const { data: userData, error: userError } = await admin.auth.getUser(token);
  if (userError || !userData.user) return respond(401, { error: "Invalid token" });
  const userId = userData.user.id;

  const storage = admin.storage.from(BUCKET);
  const folders = [userId];
  while (folders.length > 0) {
    const folder = folders.pop()!;
    while (true) {
      const { data, error } = await storage.list(folder, { limit: PAGE_SIZE });
      if (error) return respond(500, { error: "Could not list covers" });
      if (!data || data.length === 0) break;

      const files = data.filter((entry) => entry.id !== null).map((entry) => `${folder}/${entry.name}`);
      folders.push(...data.filter((entry) => entry.id === null).map((entry) => `${folder}/${entry.name}`));
      if (files.length > 0) {
        const { error: removeError } = await storage.remove(files);
        if (removeError) return respond(500, { error: "Could not delete covers" });
      }
      if (files.length === 0) break;
    }
  }

  const { error: deleteError } = await admin.auth.admin.deleteUser(userId);
  if (deleteError) return respond(500, { error: "Could not delete the account" });

  return respond(200, { deleted: true });
});
