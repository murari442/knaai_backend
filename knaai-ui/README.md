# Knaai UI

React/Vite frontend for the Knaai Spring Boot API.

## Run locally

1. Start the backend from `../knaai` with `./mvnw spring-boot:run`.
2. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the backend environment to enable admin login.
3. Run `npm install` and `npm run dev` from this directory.

The Vite development server proxies `/api` requests to `http://localhost:8080`.

The admin account is configured by the backend operator; it is not created from the UI.
