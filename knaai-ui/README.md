# Knaai UI

React/Vite frontend for the Knaai Spring Boot API.

## Run locally

1. Start the backend from `../knaai` with `./mvnw spring-boot:run`.
2. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the backend environment to enable admin login.
3. Run `npm install` and `npm run dev` from this directory.

The Vite development server proxies `/api` requests to `http://localhost:8080`.

The admin account is configured by the backend operator; it is not created from the UI.

## Deploy

### Backend (Render)

1. Push this repository to GitHub and create a Render Blueprint from it, using the root `render.yaml`.
2. Set the prompted `ADMIN_EMAIL`, `ADMIN_PASSWORD`, and `CORS_ALLOWED_ORIGINS` values. Initially, use `http://localhost:5173` for the CORS origin.
3. Deploy `knaai-api`. Render supplies the PostgreSQL connection settings and generates `JWT_SECRET`.
4. Copy the deployed API's `onrender.com` URL for the Vercel configuration.

The blueprint uses Render's free PostgreSQL plan, which expires after 30 days, and a free web service that may sleep when idle. Use a paid PostgreSQL plan for data that must persist long term.

### Frontend (Vercel)

1. Import the same GitHub repository into Vercel and set the project root to `knaai-ui`.
2. Use the Vite framework preset, build command `npm run build`, and output directory `dist`.
3. Set `VITE_API_BASE_URL` to the backend origin, for example `https://knaai-api.onrender.com` (do not append `/api`).
4. Deploy the frontend, then update Render's `CORS_ALLOWED_ORIGINS` to the Vercel site's exact origin, such as `https://knaai-ui.vercel.app`, with no trailing slash. Redeploy the backend after changing it.

Vercel environment variables are applied at build time, so redeploy the frontend whenever `VITE_API_BASE_URL` changes. For Vercel preview deployments, add their origins to `CORS_ALLOWED_ORIGINS` as a comma-separated list if they need API access.
