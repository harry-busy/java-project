# Connect your Supabase project

Project supplied by Harshal: `getogacttlorvonvysqj`. Dashboard: https://supabase.com/dashboard/project/getogacttlorvonvysqj . The publishable key has already been supplied. It is not a database password and cannot create tables.

Vercel deployment is intentionally deferred at the user's request. Complete these steps locally first.

## 1. Create the tables

Open your project's **SQL Editor**, create a new query, paste the full contents of `database/schema.sql`, then run it. It creates four tables: `campus_meta`, `students`, `courses`, and `enrollments`, with constraints and row-level security. This script is intended for the new Course26 schema; inspect existing tables before running it against a project that already uses these names.

Run `database/verify.sql` in a second query. RLS should be enabled on all four tables, and the `anon` and `authenticated` roles should have no direct table privileges. Browser users access records through the Java API. Do not add permissive browser policies to make the app work.

The live database starts empty. The Java backend does not copy fictional demo students into your live project. Add your courses and students through the authenticated workspace after connecting.

## 2. Create your administrator

Open **Authentication → Users** and create an email/password user for your own administrator account, or use an existing project user. Confirm that its email is verified so password sign-in is usable. Copy that user's UUID (its `id`), which will become `ADMIN_USER_IDS`. Keep the password in your password manager.

The application checks the verified Auth user ID against this server-side allowlist. Creating a student record does not create an administrator. User-editable metadata never grants admin access. Additional administrators can be listed as comma-separated UUIDs when you intend to authorize them.

## 3. Get the database connection details

Click **Connect** in the project dashboard. In the chooser shown in the current dashboard, select **Direct — Connection string** (the third tile, between Server and ORM). The Framework tab is for client-library examples. Inside the connection-string panel, look for the method/connection-type selector and choose **Session pooler** if available. Copy the host, port, database and user exactly as shown. The user often contains the project reference; use the value from your own dashboard. If your panel has different options, inspect those options before choosing a connection method.

Use the **database password**, which is separate from your Supabase login and administrator Auth password. Put it only in the ignored local `.env` file or a hosting secret editor, never in a GitHub file, screenshot or chat.

## 4. Fill the ignored local configuration

The project reads `.env` from its root through `scripts/run.ps1` or `scripts/run.sh`. A local `.env` has been prepared with your Supabase public details and demo mode; leave it in demo mode until the following values are complete. Replace placeholders locally:

```dotenv
APP_MODE=live
PORT=8096
DATABASE_URL=jdbc:postgresql://YOUR_SESSION_POOLER_HOST:5432/postgres?sslmode=verify-full
DATABASE_USER=USER_FROM_CONNECT_PANEL
DATABASE_PASSWORD=YOUR_DATABASE_PASSWORD
SUPABASE_URL=https://getogacttlorvonvysqj.supabase.co
SUPABASE_PUBLISHABLE_KEY=THE_PUBLISHABLE_KEY_YOU_ALREADY_SUPPLIED
ADMIN_USER_IDS=YOUR_AUTH_USER_UUID
```

These are literal values, not PowerShell expressions. Surround a value with matching quotes only if you need them for readability; the loader removes the outer quotes. Do not prefix values with `$env:` or `export`.

TLS certificate checking stays enabled. The driver uses the Java trust store. If your chosen endpoint requires a different root certificate, use the verified certificate instructions shown in Supabase's Connect panel; do not disable certificate verification to bypass an error.

## 5. Build and run

With Java 21 configured:

```powershell
.\scripts\build.ps1 -WithPostgres
.\scripts\run.ps1
```

On macOS/Linux:

```sh
sh scripts/build.sh --postgres
sh scripts/run.sh
```

Open http://localhost:8096/workspace and sign in with your administrator's email/password. Startup fails clearly if the database schema, role permissions, required configuration or TLS connection is invalid. A live failure never falls back silently to local demo data.

## 6. Verify the connection

1. `/api/health` should report `mode: live` and `persistence: PostgreSQL`.
2. The course catalogue should load without a student-record login.
3. The workspace should require sign-in; an Auth user absent from `ADMIN_USER_IDS` must be denied.
4. Create a synthetic test student and course, register the student, then restart Java. The records should remain.
5. Try the same registration again: it should be rejected as a duplicate.

Once you have run the SQL and created the Auth administrator, tell me the non-secret results or any exact error. The database password can remain entirely local.

Official references checked on 7 December 2026: [Database connections](https://supabase.com/docs/guides/database/connecting-to-postgres), [Password sign-in](https://supabase.com/docs/guides/auth/passwords), and [Auth user management](https://supabase.com/docs/guides/auth/managing-user-data).
