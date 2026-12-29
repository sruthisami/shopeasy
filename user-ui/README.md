# ShopEasy User UI (frontend)

React frontend for the ShopEasy **User Service** module. It talks only to the **API Gateway**
(`/api/v1/**` on port 8080), never to a service directly.

## Run it

- **Everything in Docker:** `cd shopeasy-platform` → `docker compose up -d --build` → http://localhost:5173
- **Development:** backend running (STS or Docker) → `cd user-ui` → `npm install` → `npm run dev` → http://localhost:5173

## Screens and the API they use

| Screen | API (through the gateway) |
|---|---|
| Register (terms + privacy consent; logs you straight in) | `POST /auth/register`, `POST /auth/login` |
| Log in / Log out | `POST /auth/login`, `POST /auth/logout` (also revokes the refresh token) |
| Forgot password | `POST /auth/forgot-password`, `POST /auth/reset-password` |
| Stay logged in | `POST /auth/refresh` - called automatically when the 15-minute access token expires |
| Profile | `GET`/`PUT`/`DELETE /users/me`, `PATCH /users/me/password` |
| Email verification | `POST /users/me/email-verification`, `POST /users/me/email-verification/confirm` |
| Profile photo | `PUT`/`GET`/`DELETE /users/me/photo` |
| Addresses (up to 10) | `GET`/`POST /users/me/addresses`, `PUT`/`DELETE /users/me/addresses/{id}`, `PATCH .../{id}/default` |
| Size & beauty (gender-based) | `GET /style-options`, `GET`/`PUT`/`DELETE /users/me/style-profile` |
| Preferences | `GET`/`PUT /users/me/preferences` |
| Download my data | `GET /users/me/export` |
| Admin (ROLE_ADMIN only) | `GET /admin/users`, `PATCH /admin/users/{id}/block`, `PATCH /admin/users/{id}/unblock` |

All paths start with `/api/v1`.

## Tech stack

React 19 · Vite 7 · React Router 7 · Leaflet + react-leaflet (OpenStreetMap, Nominatim, Geolocation API) ·
fetch wrapper with JWT + automatic refresh (`src/api/client.js`) · React Context for login state ·
shared field rules (`src/validation.js`) · plain CSS · nginx 1.27 in a multi-stage Docker build.
