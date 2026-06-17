FROM eclipse-temurin:8-jdk

WORKDIR /app

COPY src/ /app/src/
COPY data/ /app/data/

RUN mkdir -p /app/classes \
    && find /app/src -name "*.java" > /app/sources.txt \
    && javac -encoding UTF-8 -d /app/classes @/app/sources.txt

CMD ["java", "-cp", "/app/classes", "-Dfile.encoding=UTF-8", "com.dictionary.main.MainApp"]
