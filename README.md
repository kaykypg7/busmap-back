# BusMap Backend

Backend Spring Boot application for BusMap - Integration with SPTrans API for real-time bus tracking.

## 🚀 Technologies

- Java 21
- Spring Boot 3.5.5
- Spring WebFlux (Reactive)
- Maven
- Docker

## 🐳 Docker Usage

### Build the Docker image

```bash
docker build -t busmap-backend .
```

### Run with Docker

```bash
docker run -p 8080:8080 -e SPTRANS_API_TOKEN=your_token_here busmap-backend
```

### Run with Docker Compose

1. Create a `.env` file in the project root:
```env
SPTRANS_API_TOKEN=your_actual_token_here
```

2. Run the application:
```bash
docker-compose up -d
```

3. Stop the application:
```bash
docker-compose down
```

### View logs
```bash
docker-compose logs -f busmap-back
```

## 📡 API Endpoints

- `GET /api/login` - Authenticate with SPTrans API
- `GET /api/linhas?termo=8000` - Search bus lines
- `GET /api/Posicao/Linha?codigoLinha=8000` - Get bus positions for a specific line
- `GET /api/test` - Test if backend is running
- `GET /api/status` - Check authentication status

## 🔧 Local Development (without Docker)

### Prerequisites
- Java 21
- Maven

### Run locally
```bash
./mvnw spring-boot:run
```

Or on Windows:
```bash
mvnw.cmd spring-boot:run
```

## 🌐 Environment Variables

- `SPTRANS_API_TOKEN` - Your SPTrans API token (required)
- `JAVA_OPTS` - JVM options (optional, default: `-Xmx512m -Xms256m`)

## 📝 Configuration

Configure your SPTrans API token in `src/main/resources/application.properties`:

```properties
sptrans.api.token=YOUR_TOKEN_HERE
```

## 🤝 Contributing

1. Fork the project
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📄 License

This project is open source and available under the MIT License.

