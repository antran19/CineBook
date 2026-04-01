# BƯỚC 1: MÔI TRƯỜNG BUILD (Biên dịch mã nguồn)
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /app

# Copy toàn bộ code vào Docker
COPY . .

# Biên dịch code ra file .jar (Bỏ qua chạy test để build nhanh hơn)
RUN mvn clean package -DskipTests

# BƯỚC 2: MÔI TRƯỜNG CHẠY (Chỉ cần Java JRE nhẹ)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Tạo thư mục upload để lưu trữ ảnh (nối với app.upload.dir=uploads trong application.properties)
RUN mkdir -p /app/uploads

# Lấy file .jar đã build ở bước 1 sang bước 2 để chạy
COPY --from=builder /app/target/cinebook-1.0.0.jar /app/cinebook.jar

# Cấu hình Múi giờ Việt Nam
ENV TZ=Asia/Ho_Chi_Minh
RUN apk add -U tzdata && \
    cp /usr/share/zoneinfo/Asia/Ho_Chi_Minh /etc/localtime && \
    echo "Asia/Ho_Chi_Minh" > /etc/timezone

# Expose port (Mở cổng 8080 cho bên ngoài gọi vào)
EXPOSE 8080

# Lệnh khởi động Spring Boot
CMD ["java", "-jar", "/app/cinebook.jar"]
