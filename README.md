# notifications-lib

Librería Java 21 **agnóstica a frameworks** para enviar notificaciones por email, SMS y push. No es una aplicación: sin servidor, sin estado global y sin dependencias de Spring/Quarkus/CDI. Toda la configuración se hace en código.

Los proveedores **simulan** el envío (loguean con SLF4J y devuelven `NotificationResult`); las configs reflejan lo que piden las APIs reales.

## Instalación

### Maven

```xml
<dependency>
  <groupId>com.challenge</groupId>
  <artifactId>notifications-lib</artifactId>
  <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle

```gradle
implementation 'com.challenge:notifications-lib:1.0.0-SNAPSHOT'
```

Requisitos: **Java 21+**. Build local:

```bash
./mvnw clean test
./mvnw exec:java
```

## Quick start

```java
NotificationSender sender = NotificationService.builder()
    .channel(EmailChannels.sendGrid(
        SendGridConfig.builder().apiKey(System.getenv("SENDGRID_API_KEY")).build()))
    .channel(SmsChannels.twilio(
        TwilioConfig.builder()
            .accountSid(System.getenv("TWILIO_ACCOUNT_SID"))
            .authToken(System.getenv("TWILIO_AUTH_TOKEN"))
            .fromNumber("+15550001111")
            .build()))
    .channel(PushChannels.fcm(
        FcmConfig.builder()
            .projectId("my-project")
            .serviceAccountJson(System.getenv("FCM_SA_JSON"))
            .build()))
    .listener(event -> System.out.println(event))
    .build();

NotificationResult result = sender.send(
    EmailNotification.builder()
        .to("user@example.com")
        .from("noreply@example.com")
        .subject("Hello")
        .body("Welcome!")
        .build()
);

sender.shutdown();
```

Cambiar de proveedor de email es **una línea**:

```java
.channel(EmailChannels.mailgun(
    MailgunConfig.builder().apiKey(...).domain("mg.example.com").build()))
```

## Configuración por canal y proveedor

| Canal | Factory | Config |
|-------|---------|--------|
| Email | `EmailChannels.sendGrid(config)` | `SendGridConfig` → `apiKey` |
| Email | `EmailChannels.mailgun(config)` | `MailgunConfig` → `apiKey`, `domain` |
| SMS | `SmsChannels.twilio(config)` | `TwilioConfig` → `accountSid`, `authToken`, `fromNumber` |
| Push | `PushChannels.fcm(config)` | `FcmConfig` → `projectId`, `serviceAccountJson` |

Los builders validan campos obligatorios y lanzan `InvalidConfigurationException` si faltan.

## Proveedores soportados

- **SendGrid** — simula `POST /v3/mail/send`
- **Mailgun** — simula `POST /v3/{domain}/messages`
- **Twilio** — simula Messages API
- **FCM (Firebase)** — simula HTTP v1 `messages:send`

## API reference (clases principales)

| Clase | Rol |
|-------|-----|
| `Notification` | Interfaz abierta de mensaje |
| `EmailNotification` / `SmsNotification` / `PushNotification` | Tipos inmutables por canal |
| `NotificationChannel<T>` | Strategy de envío |
| `NotificationSender` | Abstracción de la API de envío (DIP) |
| `NotificationService` | Implementación concreta + builder |
| `NotificationResult` | Sealed: `Success` \| `Failure` |
| `RetryingChannel` / `RetryPolicy` | Decorator de reintentos |
| `NotificationEvent` | Sealed: `Sent` \| `Failed` \| `Retrying` |
| `EmailChannels` / `SmsChannels` / `PushChannels` | Factories de proveedores |

## Manejo de errores

Híbrido deliberado:

- **Excepciones unchecked** (`InvalidNotificationException`, `InvalidConfigurationException`): mal uso de la API en `build()` — fallan rápido.
- **`NotificationResult`**: desenlace del envío. Si no hay canal registrado → `Failure` con `CHANNEL_NOT_CONFIGURED` (no lanza).

```java
switch (result) {
    case NotificationResult.Success s -> ...
    case NotificationResult.Failure f -> ...
}
```

`ErrorCode`: `PROVIDER_ERROR`, `INVALID_RECIPIENT`, `RATE_LIMITED`, `CHANNEL_NOT_CONFIGURED`, `UNEXPECTED`.

## Async y retry

```java
RetryPolicy policy = RetryPolicy.builder()
    .maxAttempts(3)
    .initialDelay(Duration.ofMillis(100))
    .multiplier(2.0)
    .build();

NotificationSender sender = NotificationService.builder()
    .channel(RetryingChannel.wrap(EmailChannels.sendGrid(config), policy))
    .poolSize(4)
    .build();

CompletableFuture<NotificationResult> future = sender.sendAsync(notification);
CompletableFuture<List<NotificationResult>> batch = sender.sendBatch(list);
sender.shutdown();
```

Los decoradores envuelven canales; quien no los usa no paga el costo.

## Eventos

Listeners opcionales en el builder del servicio. Se invocan de forma síncrona. Una excepción en un listener se captura y se loguea; **no** interrumpe el envío.

- `NotificationSent`
- `NotificationFailed`
- `NotificationRetrying` (intentos intermedios del decorator)

Sin listeners → costo cero.

## Seguridad de credenciales

- Las credenciales se pasan **por código**; el cliente decide el origen (env vars, vault, etc.).
- **Nunca** se loguean secretos: `toString()` de las configs enmascara API keys / tokens.
- No hay archivos YAML/properties de la librería con secretos.

## Decisiones de diseño y trade-offs

1. **Un tipo por canal** — las diferencias las resuelve el sistema de tipos (`EmailNotification` vs `SmsNotification`), no mapas genéricos. Más verboso, menos errores en runtime.
2. **`Notification` abierta (no sealed)** — prioriza Open/Closed: usuarios externos agregan tipos + canales sin tocar la librería. Se sacrifica exhaustividad del `switch` en el compilador.
3. **`NotificationResult` sí sealed** — el cliente necesita matching exhaustivo del desenlace.
4. **Híbrido excepciones + Result** — excepciones solo para API misuse; Result para fallos de entrega esperables.
5. **Strategy en dos niveles** — `NotificationChannel` + factories por proveedor; cambiar proveedor = una línea.
6. **DIP en la fachada** — el cliente depende de `NotificationSender`; `NotificationService` es la implementación + builder.
7. **Frontera librería / aplicación** — la librería garantiza el *intento* de envío y reporta desenlace (Result + eventos + ids). **No** incluye colas durables, persistencia ni reintentos entre reinicios: eso es responsabilidad de la app cliente. Las colas en memoria del `ExecutorService` (async) sí son parte de la librería.

## Cómo extender (nuevo canal)

1. Crear un tipo que implemente `Notification` (con builder + id UUID).
2. Implementar `NotificationChannel<TuTipo>` (`notificationType()` + `send`).
3. Registrar: `NotificationSender sender = NotificationService.builder().channel(new TuCanal(config)).build()`.
4. (Opcional) Factory estática y decorator `RetryingChannel.wrap(...)`.

Ver el test `CustomChannelExtensibilityTest` (`FakeSlackNotification`) como prueba viva del Open/Closed.

## Roadmap / pendientes

- Templates de mensajes (Handlebars/Mustache) por canal
- Validaciones avanzadas (MX, lists de rechazo, tamaño de payload FCM)
- Métricas/hooks OpenTelemetry
- Rate limiting decorator
- Idempotency keys opcionales

## Docker

```bash
docker build -t notifications-lib .
docker run --rm notifications-lib
```

La imagen compila con Maven Wrapper y ejecuta `NotificationExamples` (3 canales, swap de proveedor, retry, batch async + eventos).

## Uso de IA

Se usó **Claude (Anthropic)** para diseñar la arquitectura mediante conversación iterativa, y un **agente de IDE (Cursor)** para la implementación guiada por el documento de decisiones de diseño del challenge.
