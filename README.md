# CampusOne AI — React + Spring Boot + MongoDB Atlas + Docker

CampusOne AI (Sri Eshwar College of Engineering) runs on **React + Vite**, **Spring Boot 3.5.6**, **Spring Data MongoDB**, and **MongoDB Atlas** with optional **Gemini API + Role-Scoped RAG** AI assistants.

---

## 1. Clean Project Structure
```text
CampusOne-Extracted/
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/campusone/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── entity/
│       │   ├── exception/
│       │   ├── repository/
│       │   ├── security/
│       │   ├── service/
│       │   └── util/
│       └── resources/application.yml
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   ├── 50x.html
│   └── assets/
├── scripts/
│   └── migrate_mysql_to_mongodb.py
├── uploads/
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## 2. How to Generate a Gemini API Key
1. Go to **Google AI Studio**: https://aistudio.google.com/apikey
2. Sign in with your Google account.
3. Click **Create API key** -> select an existing Google Cloud project (or create a new one) -> click **Create API key in existing/new project**.
4. Copy the generated key (`AIza...`).
5. Add these values to your root `.env` file:
   ```env
   GEMINI_ENABLED=true
   GEMINI_API_KEY=your-copied-api-key
   GEMINI_MODEL=gemini-2.0-flash
   GEMINI_RAG_EMBEDDINGS=false
   ```
   *(Set `GEMINI_RAG_EMBEDDINGS=true` if you also want `text-embedding-004` semantic vector reranking on top of BM25 RAG retrieval.)*
6. Restart the backend so the AI Assistants (`Admin`, `Staff/HOD`, and `Student`) use Gemini + RAG immediately.

---

## 3. MongoDB Atlas Setup (Cross-Laptop)
1. Log in to **MongoDB Atlas** -> **Database Access** and verify your database user has `readWrite` permission on `college-management`.
2. Go to **Network Access** -> **Add IP Address** -> **Add Current IP Address** on any new laptop (or `0.0.0.0/0` only for controlled dev teams).
3. Copy `.env.example` to `.env` (`Copy-Item .env.example .env`) and set `MONGODB_URI`, `MONGODB_DATABASE`, `JWT_SECRET` (32+ chars), `ADMIN_EMAIL`, and `ADMIN_PASSWORD`.

> **Note**: Never commit `.env` to GitHub or expose credentials in frontend code/logs.

---

## 4. Run Locally (Windows PowerShell)

### Backend (Port 8080)
```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}
& ".tools\apache-maven-3.9.9\bin\mvn.cmd" "-Dmaven.repo.local=.tools\m2" -f backend\pom.xml clean package -DskipTests
java "-Djava.net.preferIPv4Stack=true" -jar backend\target\campusone-backend-0.0.1-SNAPSHOT.jar
```

### Frontend (Port 5173)
```powershell
npm --prefix frontend install
npm --prefix frontend run dev
```
Open **http://localhost:5173/** in your browser (`vite preview` proxies `/api/*` to `http://localhost:8080`).

---

## 5. Run with Docker Compose (Optional)
```powershell
docker compose up -d --build
```
- Frontend (Nginx): **http://localhost:8088/** (proxies `/api/*` to `backend:8080`)
- Backend (Spring Boot): **http://localhost:8080/**

---

## 6. Password Rules (Preserved)
- **Student**: `sece` + lowercase department code + admission year (e.g. `seceaiml2024`)
- **Staff / HOD**: `sece` + lowercase department code (e.g. `seceaiml`)
- `mustChangePassword` is `false`.

---

## 7. Migrating Existing Local MySQL Data (Optional)
```powershell
pip install pymysql pymongo dnspython python-dotenv
python scripts\migrate_mysql_to_mongodb.py --mysql-host localhost --mysql-port 3306 --mysql-user root --mysql-password <your-mysql-password> --mysql-db campusone
```
