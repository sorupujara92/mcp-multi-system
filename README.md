# MCP Multi-System (`mcp-multi-system`)

A multi-module Spring Boot & Spring AI application demonstrating the **Model Context Protocol (MCP)** over reactive WebFlux using **Groq** as the LLM provider.

---

## Architecture Overview

```text
[User / HTTP Client]
        │
        ▼  GET /ask?question=...
┌──────────────────────────────┐
│     mcp-client-gateway       │  (Port 8080 - Spring WebFlux + Spring AI)
│  - Connects to Groq API      │
│  - Discovers remote MCP tools│
└──────────────┬───────────────┘
               │  MCP Transport (SSE / Streamable-HTTP)
               ▼
┌──────────────────────────────┐
│      mcp-server-orders       │  (Port 8081 - Spring WebFlux MCP Server)
│  - Exposes @Tool methods     │
│  - Order lookup service      │
└──────────────────────────────┘
```

### Modules
* **`mcp-server-orders`**: Exposes domain tools (`get_order_details`) via Spring AI's `MethodToolCallbackProvider`.
* **`mcp-client-gateway`**: Reactive WebFlux gateway that routes natural-language prompts to **Groq** (`openai/gpt-oss-120b`) and automatically executes tool calls against `mcp-server-orders`.

---

## Tech Stack
* **Java**: 17+ (Tested on Java 21)
* **Spring Boot**: 3.4.5 (WebFlux / Netty)
* **Spring AI**: 1.0.0 (`spring-ai-starter-model-openai`, `spring-ai-starter-mcp-client-webflux`, `spring-ai-starter-mcp-server-webflux`)
* **LLM Provider**: Groq (OpenAI-compatible endpoint)

---

## Prerequisites
1. **JDK 17 or 21** installed.
2. **Maven 3.8+** installed.
3. A valid **Groq API Key** (`gsk_...`).

---

## Configuration

### 1. MCP Server (`mcp-server-orders/src/main/resources/application.yml`)
```yaml
server:
  port: 8081

spring:
  application:
    name: mcp-server-orders
  ai:
    mcp:
      server:
        name: order-mcp-server
        version: 1.0.0
        type: ASYNC
```

### 2. MCP Client Gateway (`mcp-client-gateway/src/main/resources/application.yml`)
```yaml
server:
  port: 8080

spring:
  application:
    name: mcp-client-gateway
  ai:
    openai:
      api-key: ${GROQ_API_KEY}
      base-url: https://api.groq.com/openai
      chat:
        options:
          model: openai/gpt-oss-120b
          temperature: 0.2
    mcp:
      client:
        enabled: true
        initialized: true
        name: order-mcp-client
        version: 1.0.0
        type: ASYNC
        toolcallback:
          enabled: true
        sse:
          connections:
            orders:
              url: http://localhost:8081
```
*(Note: Spring AI `1.0.0` uses `sse` transport. To use `streamable-http` with `protocol: STREAMABLE`, upgrade `<spring-ai.version>` in the root `pom.xml` to `1.1.0+`.)*

---

## Running the Project
Start the **MCP server first** so the client can discover its `@Tool` definitions during startup.

### Step 1: Build the Parent Project
```bash
mvn clean install -DskipTests
```

### Step 2: Start `mcp-server-orders` (Terminal 1)
```bash
mvn -pl mcp-server-orders spring-boot:run
```
Verify startup logs show:
```text
McpServerAutoConfiguration : Registered tools: 1
NettyWebServer             : Netty started on port 8081 (http)
```

### Step 3: Set Groq API Key & Start `mcp-client-gateway` (Terminal 2)

**Linux / macOS:**
```bash
export GROQ_API_KEY="gsk_your_actual_groq_api_key"
mvn -pl mcp-client-gateway spring-boot:run
```

**Windows (PowerShell):**
```powershell
$env:GROQ_API_KEY="gsk_your_actual_groq_api_key"
mvn -pl mcp-client-gateway spring-boot:run
```

**Windows (CMD):**
```cmd
set GROQ_API_KEY=gsk_your_actual_groq_api_key
mvn -pl mcp-client-gateway spring-boot:run
```

---

## Testing the Endpoint
Query an existing sample order (`ORD-101` or `ORD-102`):

```bash
curl "http://localhost:8080/ask?question=Order%20id%20ORD-102%20item%20and%20total%20value"
```

**Sample Order Data:**
* `ORD-101`: Alice — Mechanical Keyboard (`$149.99`, `SHIPPED`)
* `ORD-102`: Bob — USB-C Dock (`$89.50`, `PROCESSING`)

---

## Key Implementation Notes
* **Plain return types on `@Tool` methods**: Return standard Java records/POJOs (e.g., `Order`) rather than `Mono<Order>` so Jackson serializes the tool output into valid JSON for the LLM.
* **Non-blocking WebFlux boundary**: Because Spring AI's `ChatClient.call()` performs blocking HTTP I/O internally via `RestClient`, wrap `.call()` in `Mono.fromCallable(() -> ...).subscribeOn(Schedulers.boundedElastic())` inside WebFlux controllers.
* **Spring Security**: If `spring-boot-starter-security` is on the classpath, configure a `SecurityWebFilterChain` permitting `/ask` (or remove the starter for local testing).
