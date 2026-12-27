# Cloud Service

REST API для облачного хранилища файлов с аутентификацией по токену.

## Описание проекта

Сервис предоставляет возможность:

- **Аутентификации** — получение и аннулирование токена доступа
- **Загрузки файлов** — отправка файлов на сервер
- **Скачивания файлов** — получение файлов с сервера
- **Удаления файлов** — удаление файлов с сервера
- **Переименования файлов** — изменение имени файла на сервере
- **Списка файлов** — просмотр списка загруженных файлов с опциональным ограничением

## Технологии

- **Java 21**
- **Spring Boot 4.1.1**
- **Maven** — система сборки
- **JUnit 5** — фреймворк для тестирования
- **MockMvc** — тестирование контроллеров
- **SLF4J + Logback** — логирование

## Структура проекта

```
src/main/java/ru/netology/diploma/
├── controller/
│   └── CloudController.java          # REST-контроллер с эндпоинтами
├── dto/
│   ├── LoginRequest.java             # Тело запроса авторизации
│   ├── LoginResponse.java            # Ответ с токеном
│   ├── RenameRequest.java            # Тело запроса переименования
│   ├── Error.java                    # Модель ошибки
│   └── FileListItem.java             # Элемент списка файлов
├── service/
│   ├── AuthTokenService.java         # Управление токенами
│   └── FileStorageService.java       # Операции с файлами
├── exception/
│   ├── BadRequestException.java      # 400 — некорректный запрос
│   ├── UnauthorizedException.java    # 401 — неавторизован
│   ├── FileStorageException.java     # Базовый для файловой системы
│   ├── DirectoryCreationException.java
│   ├── FileReadException.java
│   ├── FileWriteException.java
│   ├── FileDeleteException.java
│   ├── FileRenameException.java
│   ├── FileListException.java
│   └── GlobalExceptionHandler.java   # Глобальная обработка ошибок
└── config/
    └── WebConfig.java                # CORS-конфигурация
```

## Сборка и запуск

### Требования

- Java 21 или выше
- Maven 3.6+

### Сборка проекта

```powershell
./mvnw.cmd clean package
```

Или без запуска тестов:

```powershell
./mvnw.cmd clean package -DskipTests
```

### Запуск

```powershell
./mvnw.cmd spring-boot:run
```

Или запуск собранного JAR:

```powershell
java -jar target/diploma-0.0.1-SNAPSHOT.jar
```

Сервер запустится на `http://localhost:8080`.

### Конфигурация

Основные параметры в `src/main/resources/application.properties`:

| Параметр | По умолчанию | Описание |
|----------|-------------|----------|
| `server.port` | `8080` | Порт сервера |
| `cloud.storage.location` | `./uploads` | Директория для хранения файлов |
| `spring.servlet.multipart.max-file-size` | `100MB` | Максимальный размер файла |
| `spring.servlet.multipart.max-request-size` | `100MB` | Максимальный размер запроса |

## API Reference

### Базовый URL

```
http://localhost:8080
```

### Аутентификация

Все эндпоинты, кроме `/login`, требуют передачу токена в заголовке `auth-token`.

---

#### POST `/cloud/login`

Авторизация и получение токена.

**Request body:**
```json
{
  "login": "username",
  "password": "password"
}
```

**Response 200:**
```json
{
  "authToken": "uuid-token-here"
}
```

**Response 400:**
```json
{
  "message": "Login is required",
  "id": 400
}
```

---

#### POST `/cloud/logout`

Аннулирование токена.

**Headers:**
- `auth-token`: токен, полученный при логине

**Response 200:** `OK`

---

#### POST `/cloud/file`

Загрузка файла.

**Parameters:**
- `filename` (query) — имя файла
- `auth-token` (header) — токен авторизации

**Content-Type:** `multipart/form-data`

**Response 200:** `OK`

---

#### DELETE `/cloud/file`

Удаление файла.

**Parameters:**
- `filename` (query) — имя файла для удаления
- `auth-token` (header) — токен авторизации

**Response 200:** `OK`

---

#### GET `/cloud/file`

Скачивание файла.

**Parameters:**
- `filename` (query) — имя файла для скачивания
- `auth-token` (header) — токен авторизации

**Response 200:** файл в теле ответа (application/octet-stream)

---

#### PUT `/cloud/file`

Переименование файла.

**Parameters:**
- `filename` (query) — текущее имя файла
- `auth-token` (header) — токен авторизации

**Request body:**
```json
{
  "name": "new-filename.txt"
}
```

**Response 200:** `OK`

---

#### GET `/cloud/list`

Получение списка файлов.

**Parameters:**
- `limit` (query, optional) — максимальное количество файлов
- `auth-token` (header) — токен авторизации

**Response 200:**
```json
{
  "file1.txt": {
    "filename": "file1.txt",
    "size": 1024
  },
  "file2.txt": {
    "filename": "file2.txt",
    "size": 2048
  }
}
```

---

## Тестирование

### Запуск всех тестов

```powershell
./mvnw.cmd test
```

### Запуск только unit-тестов сервисов

```powershell
./mvnw.cmd test -Dtest=**/service/*Test
```

### Запуск только интеграционных тестов контроллера

```powershell
./mvnw.cmd test -Dtest=**/controller/*Test
```

### Покрытие тестами

- `AuthTokenServiceTest` — 8 тестов (создание, валидация, отзыв токенов)
- `FileStorageServiceTest` — 17 тестов (CRUD операции, лимиты, исключения)
- `CloudControllerTest` — 17 тестов (все эндпоинты, валидация токенов, ошибки)

## Логирование

Проект использует SLF4J + Logback. Уровни логирования:

| Уровень | Когда используется |
|---------|-------------------|
| `INFO` | Основные действия (логин, загрузка, скачивание) |
| `WARN` | Предупреждения (пустые поля, несуществующие файлы) |
| `ERROR` | Ошибки (невозможно прочитать/записать файл) |
| `DEBUG` | Детали (валидация токенов) |

Логи доступны в консоли при запуске и в файле `logs/application.log` (при настройке file appender).
