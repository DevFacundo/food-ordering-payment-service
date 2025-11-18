💳 Payment Service - Food Ordering
Microservicio de procesamiento de pagos para Food Ordering API. Maneja transacciones con Mercado Pago, pagos en efectivo, webhooks y trazabilidad completa de pagos.

🎯 Propósito
Este microservicio desacopla la lógica de pagos de la API principal, permitiendo:

✅ Escalabilidad independiente
✅ Aislamiento de fallas
✅ Integración segura con proveedores de pago (Mercado Pago)
✅ Trazabilidad completa de transacciones
✅ Idempotencia en operaciones de pago


🏗️ Arquitectura
┌─────────────────┐     JWT      ┌──────────────────┐
│  Food Ordering  │ ◄────────────► │ Payment Service  │
│      API        │   Internal    │                  │
│   (Port 8080)   │    Secret     │   (Port 8081)    │
└─────────────────┘               └──────────────────┘
│                                   │
▼                                   ▼
┌──────────┐                       ┌──────────┐
│   DB 1   │                       │   DB 2   │
│ (Orders) │                       │(Payments)│
└──────────┘                       └──────────┘
│
▼
┌─────────────┐
│  Mercado    │
│    Pago     │
└─────────────┘

🚀 Características
Pagos Electrónicos (Mercado Pago)

Creación de preferencias de pago
Checkout embebido o redireccionado
Procesamiento de webhooks en tiempo real
Validación de firma HMAC
Reintentos automáticos

Pagos en Efectivo

Confirmación por staff autorizado
Registro de quién confirma el pago
Notificación en tiempo real vía SSE

Seguridad

JWT compartido con Food Ordering API
Validación de contexto (foodVenueId)
Secret compartido para endpoints internos
Idempotencia en todas las operaciones

Trazabilidad

PaymentIntent: Intención de pago del cliente
PaymentTransaction: Transacción con el proveedor
WebhookEvent: Registro de todos los webhooks recibidos


🛠️ Tecnologías

Java 21
Spring Boot 3.4
Spring Security + JWT
PostgreSQL (Base de datos independiente)
Mercado Pago SDK
WebClient (Comunicación con Food Ordering API)
Lombok
Swagger/OpenAPI


📁 Estructura del Proyecto
plaintextcom.group_three.payment_service
│
├── config                 # Configuración (MercadoPago, Security, WebClient)
├── controllers            # REST Controllers
│   ├── PaymentController.java
│   └── WebhookController.java
├── dto                    # Data Transfer Objects
├── enums                  # Enums (PaymentProvider, TransactionStatus, etc.)
├── exceptions             # Manejo de errores
├── models                 # Entidades JPA
│   ├── PaymentIntent.java
│   ├── PaymentTransaction.java
│   └── WebhookEvent.java
├── repositories           # Repositorios JPA
├── security               # Filtros JWT y autenticación
├── services               # Lógica de negocio
│   ├── PaymentOrchestrationService.java
│   ├── MercadoPagoService.java
│   ├── CashPaymentService.java
│   └── FoodOrderingApiClient.java
└── PaymentServiceApplication.java

⚙️ Instalación
1. Clonar el repositorio
   bashgit clone https://github.com/tu-usuario/payment-service.git
   cd payment-service
2. Crear base de datos
   sql-- PostgreSQL
   CREATE DATABASE payment_service_db;

-- O MySQL
CREATE DATABASE payment_service_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
3. Configurar variables de entorno
   Crear archivo .env o configurar en IntelliJ:
   propertiesJWT_KEY=tu-jwt-secret-compartido-con-food-ordering-api
   INTERNAL_SECRET=tu-secreto-interno-compartido
   FOOD_ORDERING_API_URL=http://localhost:8080/api/v1
   FRONTEND_URL=http://localhost:4200

PAYMENT_DB_URL=jdbc:postgresql://localhost:5432/payment_service_db
PAYMENT_DB_USER=postgres
PAYMENT_DB_PASSWORD=tu-password

MERCADOPAGO_ACCESS_TOKEN=TEST-your-access-token
MERCADOPAGO_PUBLIC_KEY=TEST-your-public-key
MERCADOPAGO_WEBHOOK_URL=https://your-ngrok-url.ngrok.io/api/v1/webhooks/mercadopago
MERCADOPAGO_WEBHOOK_SECRET=your-webhook-secret
4. Ejecutar
   bash./mvnw spring-boot:run
5. Acceder a Swagger
   http://localhost:8081/swagger-ui/index.html

🔐 Autenticación
El Payment Service comparte el mismo JWT que Food Ordering API:

Cliente hace login en Food Ordering API
Recibe JWT con claims: userId, foodVenueId, role, etc.
Food Ordering API envía ese JWT al Payment Service
Payment Service valida el JWT con el mismo secret


📌 Endpoints Principales
Pagos
MétodoEndpointDescripciónRolesPOST/api/v1/payments/mercadopago/initiateIniciar pago con MPCLIENT, GUEST, STAFFPOST/api/v1/payments/cash/confirmConfirmar pago efectivoSTAFF, ADMINGET/api/v1/payments/{id}/statusConsultar estadoAuthenticated
Webhooks
MétodoEndpointDescripciónPOST/api/v1/webhooks/mercadopagoRecibir notificaciones de MP

🔄 Flujo de Pago con Mercado Pago
1. Cliente selecciona órdenes en Food Ordering API
   ↓
2. Food Ordering API crea Payment (PENDING)
   ↓
3. Food Ordering API llama a Payment Service
   ↓
4. Payment Service crea PaymentIntent
   ↓
5. Payment Service llama a Mercado Pago API
   ↓
6. MP retorna checkout URL
   ↓
7. Cliente completa pago en MP
   ↓
8. MP envía webhook a Payment Service
   ↓
9. Payment Service valida y actualiza PaymentIntent
   ↓
10. Payment Service notifica a Food Ordering API
    ↓
11. Food Ordering API actualiza Payment (COMPLETED)
    ↓
12. SSE notifica a todos en la mesa

🧪 Testing con Mercado Pago
Obtener Credenciales TEST

Crear cuenta en https://www.mercadopago.com.ar/developers
Ir a "Tus integraciones" → "Credenciales"
Copiar Access Token TEST y Public Key TEST

Configurar Webhooks con ngrok
bash# Instalar ngrok
brew install ngrok  # Mac
# O descargar de https://ngrok.com/

# Exponer puerto 8081
ngrok http 8081

# Copiar URL HTTPS (ej: https://abc123.ngrok.io)
# Configurar en Mercado Pago:
# https://abc123.ngrok.io/api/v1/webhooks/mercadopago
Tarjetas de Prueba
✅ Aprobada:
Número: 5031 7557 3453 0604
CVV: 123
Vencimiento: 11/25

❌ Rechazada:
Número: 5031 4332 1540 6351
CVV: 123
Vencimiento: 11/25

🗄️ Modelo de Datos
PaymentIntent
Representa la intención de pago del cliente.
java- publicId (UUID)
- foodVenueId (UUID)
- mainPaymentId (UUID) // ID en Food Ordering API
- orderIds (List<UUID>)
- amount (BigDecimal)
- provider (MERCADO_PAGO, CASH)
- status (PENDING, COMPLETED, FAILED)
- idempotencyKey (String)
  PaymentTransaction
  Transacción con el proveedor de pagos.
  java- publicId (UUID)
- paymentIntent (FK)
- provider (MERCADO_PAGO, CASH)
- type (CHARGE, REFUND)
- status (PENDING, COMPLETED, FAILED)
- externalReference (String)
- checkoutUrl (String)
  WebhookEvent
  Registro de webhooks recibidos.
  java- publicId (UUID)
- provider (MERCADO_PAGO)
- externalEventId (String)
- eventType (String)
- payload (TEXT)
- processed (Boolean)

🔒 Seguridad
Multi-tenancy

Cada pago está asociado a un foodVenueId
Se valida que el JWT tenga el contexto correcto
Los pagos de un venue no pueden afectar a otro

Idempotencia

Clave única: idempotencyKey = foodVenueId + mainPaymentId + orderIds.hash
Si se reintenta la operación, se retorna el pago existente

Validación de Webhooks

Firma HMAC con secret de Mercado Pago
Validación de eventos duplicados
Verificación de que el pago pertenece al venue correcto


📊 Monitoreo
Health Check
bashcurl http://localhost:8081/actuator/health
Logs
Los logs incluyen:

Todas las llamadas a Mercado Pago
Webhooks recibidos y procesados
Errores de comunicación con Food Ordering API
Transacciones completadas


🚢 Deployment
Con Docker
dockerfileFROM openjdk:21-jdk-slim
WORKDIR /app
COPY target/payment-service-1.0.0-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
bashdocker build -t payment-service .
docker run -p 8081:8081 --env-file .env payment-service
En Render/Railway

Conectar repositorio
Configurar variables de entorno
Deploy automático en cada push


🤝 Comunicación con Food Ordering API
Food Ordering API → Payment Service
java// Requiere JWT válido
POST /api/v1/payments/mercadopago/initiate
Headers: Authorization: Bearer <jwt>
Payment Service → Food Ordering API
java// Requiere Internal Secret
POST /api/v1/internal/payments/{id}/complete
Headers: X-Internal-Secret: <secret>

📝 Licencia
MIT License - Desarrollado por el equipo de Food Ordering

👥 Equipo

Rodrigo Lang - Backend Lead
Ezequiel Santalla - Backend Dev
Facundo Aguilera - Backend Dev



📧 Contacto
Email: foodorderingapplicationweb@gmail.com
GitHub: https://github.com/RodriLang/food_ordering_API

🔗 Recursos

Documentación Mercado Pago
Food Ordering API
Postman Collection