# NoQs HireFlow

## Run everything
    cp .env.example .env      # fill in the values
    docker compose up --build
App: http://localhost:3000. API docs: http://localhost:8080/swagger-ui.html

## Develop
    docker compose up db
    cd backend && mvn spring-boot:run     # JDK 25, Maven 3.9; export DB_PASSWORD and JWT_SECRET first
    cd frontend && npm ci && npm run dev  # Node 22

This is a starter: no business endpoints or seeded users yet.
