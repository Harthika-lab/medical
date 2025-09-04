# Java Spring Boot Backend (Medical Image Analysis Demo)

## Requirements
- Java 17+
- Maven (mvn) installed

## Run
```bash
cd backend
mvn spring-boot:run
```
Server runs at http://localhost:8080
- GET /health
- POST /analyze (multipart form: file field 'file')

This is a demo: it reads common image formats via ImageIO (JPG/PNG). DICOM not supported here.
