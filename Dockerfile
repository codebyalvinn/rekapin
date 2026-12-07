FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY RekapNilai.java ServerRekap.java index.html ./
RUN javac RekapNilai.java ServerRekap.java
CMD ["java", "ServerRekap"]
