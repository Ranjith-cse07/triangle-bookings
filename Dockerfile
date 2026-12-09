FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN javac -d out src/MovieBookingServer.java
EXPOSE 8085
CMD ["java", "-cp", "out", "MovieBookingServer"]
