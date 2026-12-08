# Deploying MediConnect on Oracle Cloud (free)

For managed hosting, see [Vercel and Render](#vercel-and-render).

The whole app runs on one Oracle Cloud **Always Free** server with Docker:

```
https://your-address/        landing page and the React app   (Caddy, which also handles HTTPS)
https://your-address/api     Spring Boot API
https://your-address/sso     Keycloak sign-in
PostgreSQL                   inside the server only, never open to the internet
```

You need about an hour the first time. Everything below is free.

---

## 1. Create the Oracle Cloud account

1. Sign up at **https://signup.cloud.oracle.com**. Oracle asks for a debit or credit card to check your identity; Always Free resources are not charged.
2. When it asks for a **Home Region**, choose **Singapore** (closest to Bangladesh).
   **This cannot be changed later**, and free servers can only be made in the home region.

## 2. Create the server

In the Oracle console: **Menu → Compute → Instances → Create instance**.

| Setting | Choose |
|---|---|
| Name | `mediconnect` |
| Image | **Canonical Ubuntu 24.04** (click *Change image*) |
| Shape | *Change shape* → **Ampere** → **VM.Standard.A1.Flex**, **2 OCPUs, 12 GB memory** (up to 4 OCPUs / 24 GB is still free) |
| Networking | keep the new virtual cloud network, and make sure **Assign a public IPv4 address** is on |
| SSH keys | **Generate a key pair** and **download the private key**. Keep it safe: it is the only way in |

Click **Create**. Copy the **Public IP address** when it shows (for example `129.154.20.31`).

> **"Out of capacity"?** Free ARM machines are popular. Try another *Availability domain* on the same page, or try again later in the day.

## 3. Open the web ports (80 and 443)

Oracle blocks them twice; open both.

**a. In the console:** on the instance page click the **subnet** link → **Security Lists** → the default list → **Add Ingress Rules**:

| Source CIDR | IP Protocol | Destination port |
|---|---|---|
| `0.0.0.0/0` | TCP | `80,443` |

**b. On the server** (after step 4 logs you in):

```bash
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

## 4. Log in to the server

On your own computer (Linux or macOS; on Windows use PowerShell the same way):

```bash
chmod 600 ~/Downloads/ssh-key-*.key
ssh -i ~/Downloads/ssh-key-*.key ubuntu@129.154.20.31      # your public IP
```

## 5. Install Docker

```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit
```

Log in again (step 4) so the `docker` group applies, then check: `docker run --rm hello-world`.

## 6. Get the code and fill in the settings

```bash
git clone https://github.com/sajedin-siam/Medivyn.git
cd Medivyn/deploy
cp .env.example .env
nano .env
```

Fill in `.env`:

- **`DOMAIN`**: no domain needed. Take your public IP, replace the dots with dashes and add `.sslip.io`:
  `129.154.20.31` → `DOMAIN=129-154-20-31.sslip.io`. If you own a domain, point an `A` record at the IP and use it instead.
- **`DB_PASSWORD`**, **`KEYCLOAK_ADMIN_PASSWORD`**, **`KEYCLOAK_BACKEND_SECRET`**: run `openssl rand -base64 24` three times and paste one value into each.
- **`REPORTS_ENCRYPTION_KEY`**: paste the output of `openssl rand -base64 32`. **Back this value up somewhere safe**: without it, uploaded reports can never be decrypted.
- **`DEMO_DATA`**: leave `false` in this deployment. Use the root Compose file for local demo identities.
- **`AI_MODE`** / **`GEMINI_API_KEY`**: leave `mock`, or set `gemini` and your key.

Save with `Ctrl+O`, `Enter`, `Ctrl+X`.

## 7. Start it

```bash
docker compose up -d --build
```

The first build takes 5–10 minutes. Then open **https://129-154-20-31.sslip.io** (your `DOMAIN`). The first visit can take a minute while Caddy gets the HTTPS certificate.

Check that everything runs:

```bash
docker compose ps            # all four services should be "running"
docker compose logs -f web   # Caddy: certificate messages
docker compose logs -f backend
```


## 8. Turn on daily backups

```bash
crontab -e
```

Add this line (backs up at 03:00 every night and keeps 14 days in `~/backups`):

```
0 3 * * * /home/ubuntu/Medivyn/deploy/backup.sh >> /home/ubuntu/backup.log 2>&1
```

A backup on the same server is lost with the server, so copy them off from your own computer. Keep the original `REPORTS_ENCRYPTION_KEY` in separate secure storage and use it on the restored server:

```bash
scp -i ~/Downloads/ssh-key-*.key -r ubuntu@129.154.20.31:backups ./mediconnect-backups
```

---

## Everyday tasks

| Task | Command (in `~/Medivyn/deploy`) |
|---|---|
| Deploy new code from GitHub | `git pull && docker compose up -d --build` |
| See logs | `docker compose logs -f backend` (or `keycloak`, `web`, `db`) |
| Restart everything | `docker compose restart` |
| Stop | `docker compose down` (data is kept) |
| Keycloak admin console | `https://your-address/sso/admin`, user `admin`, password `KEYCLOAK_ADMIN_PASSWORD` |
| Restore a database backup | see below |

### Restoring a backup

Stop what uses the database, load the backup (it replaces both the app's and Keycloak's databases), then start again.
Two errors about the role `mediconnect` are expected and harmless.

```bash
backup=~/backups/backup-YYYY-MM-DDTHHMMSSZ-XXXXXXXX
docker compose stop backend keycloak
gunzip -c "$backup/db.sql.gz" | docker compose exec -T db psql -q -U mediconnect -d postgres
docker compose start keycloak backend
```

To restore the uploaded report files too (with the backend running):

```bash
docker compose exec -T backend tar xzf - -C /data < "$backup/reports.tar.gz"
```

## Things to know

- **Keep the server busy enough.** Oracle may reclaim an Always Free server that stays almost idle for 7 days. Upgrading the account to *Pay As You Go* stops that and still costs nothing as long as you stay within the free limits (set a budget alert to be sure).
- **The Keycloak realm is imported only on the first start.** Later edits to `keycloak/mediconnect-realm.json` do not apply to a running server; make them in the Keycloak admin console.
- **Google sign-in** needs `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in `deploy/.env`, and in Google Cloud the redirect URI `https://your-address/sso/realms/mediconnect/broker/google/endpoint`.
- **No certificate / site does not open?** Ports 80 and 443 are not open: re-check both parts of step 3.

## Before real patients use it

- Keep `DEMO_DATA=false`. On an existing deployment, remove demo users and revoke their sessions in the Keycloak admin console. The first-start import does not change an existing realm.
- A hospital admin account and the hospital itself are created only by the demo data today. Real use needs the first admin to be set up by hand (create the user in Keycloak with the `HOSPITAL_ADMIN` role and a matching row in the database); this is not automated yet.
- Leave `REPORTS_EXTERNAL_SUMMARIES=false` unless your deployment is approved to send original report files to Gemini. `AI_MODE=gemini` enables live chat and requires a Gemini key.
- The Keycloak admin console is reachable from the internet at `/sso/admin`; keep `KEYCLOAK_ADMIN_PASSWORD` long and secret.

Reports shared before the hospital access migration must be shared again. Historical name-only delivery markers do not grant access.

The hospital-ownership migration leaves bills and blood requests without an unambiguous hospital out of admin views. Verify ownership before assigning those records. Patients retain access to their own records.

If identity cleanup also fails during registration, the backend logs the incomplete Keycloak user ID or the staging username. Verify that the identity is incomplete and has no application account before removing it in Keycloak and asking the person to retry.

## Vercel and Render

Vercel serves the React app and forwards `/api` to Render. Render runs the Spring Boot API and Keycloak with separate PostgreSQL databases in Singapore. The API uses a persistent disk for encrypted uploads, and the Blueprint generates the shared Keycloak client secret and report encryption key. Review the resource costs before applying the Blueprint. [Render pricing](https://render.com/pricing)

1. Connect this GitHub repository to Vercel. Set the project root to `frontend` and the production branch to `main`. Choose the final frontend origin using your project’s Vercel domain or your custom domain.
2. Connect the same repository to Render and create a Blueprint from `render.yaml` on `main`. Set `APP_URL` to the frontend origin, including `https://` and omitting a trailing slash. Use the assigned Render URLs for the API and Keycloak. [Render Blueprints](https://render.com/docs/infrastructure-as-code)
3. Set these environment variables in the Vercel project and deploy the production build.

   | Variable | Value |
   |---|---|
   | `MEDIVYN_API_ORIGIN` | API origin such as `https://medivyn-api.onrender.com` |
   | `VITE_KEYCLOAK_URL` | Keycloak realm URL such as `https://medivyn-auth.onrender.com/realms/mediconnect` |

   Vercel builds the frontend in live mode. Apply the same configuration to preview deployments only if the associated Keycloak client permits their origins. For Google sign-in, configure `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` on the Keycloak service. The Google redirect address is the Keycloak origin plus `/realms/mediconnect/broker/google/endpoint`. If the production frontend origin changes after first boot, update the Keycloak client’s redirect URLs, logout redirect URLs, and web origin in the admin console.

### First hospital administrator

The hosted realm starts without demo users. After the API is healthy, sign into the Keycloak administration console with the bootstrap credentials from the Render service. In the `mediconnect` realm, create the first staff user with their email as their login and assign the `HOSPITAL_ADMIN` realm role. Copy the ID shown in the Keycloak user details before the user signs in to the app.

Connect to **`medivyn-app-db`**, the application database, using the Render Postgres connection instructions. If you connect from your workstation, temporarily allow only its IP and remove the rule afterward. In a new deployment with no hospitals, enter the hospital and user details at the prompts.

```sql
\prompt 'Hospital name: ' hospital_name
\prompt 'Hospital area: ' hospital_area
\prompt 'Keycloak user ID: ' staff_id
\prompt 'Staff email: ' staff_email
\prompt 'Staff name: ' staff_name
begin;
insert into hospital (id, name, area, capacity, distance_km, accepts_referrals)
values ('main-hospital', :'hospital_name', :'hospital_area', 'UNCONFIRMED', 0, false);
insert into users (id, name, email, role, hospital_id)
values (:'staff_id', :'staff_name', :'staff_email', 'HOSPITAL_ADMIN', 'main-hospital');
commit;
```

Doctors who register are assigned to the default hospital name. If the hospital uses a different name, set `DEFAULT_HOSPITAL_NAME` on the API service to match before taking registrations.

Verify the frontend’s `/api/health` returns `ok`, sign in with the provisioned admin account, then upload and download a synthetic report with a test patient account. Keep a separate secure copy of `REPORTS_ENCRYPTION_KEY` with the recovery plan for the report disk.

### Free full-stack demo

Use `deploy/render/free.yaml` as the Render Blueprint path for a temporary demo. It creates two free web services and one free PostgreSQL instance. The API stores encrypted reports in its own schema and Keycloak uses the default schema in the same instance. Set `search_path` to `medivyn` before running the application bootstrap SQL. Use synthetic data. The free database expires after 30 days, the services sleep when idle, and web-service hours are shared across the Render workspace. [Render free-tier limits](https://render.com/docs/free)
