FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY backend ./backend
RUN mkdir -p backend/out backend/data && javac -cp "backend/lib/*" -d backend/out $(find backend/src -name "*.java")
EXPOSE 8080
CMD ["java", "-cp", "backend/out:backend/lib/*", "medisetu.MainServer"]