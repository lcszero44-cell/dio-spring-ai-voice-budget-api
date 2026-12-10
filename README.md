# 🎙️ DIO Spring AI Voice Budget API

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 3.4](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI 1.0](https://img.shields.io/badge/Spring%20AI-1.0.0-6DB33F?style=for-the-badge&logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![Maven CI](https://github.com/lcszero44-cell/dio-spring-ai-voice-budget-api/actions/workflows/maven-ci.yml/badge.svg)](https://github.com/lcszero44-cell/dio-spring-ai-voice-budget-api/actions/workflows/maven-ci.yml)
[![DIO Challenge](https://img.shields.io/badge/DIO-Desafio%20de%20Projeto-7B2CBF?style=for-the-badge)](https://www.dio.me/)

> **API Inteligente de Orçamento por Voz com Reconhecimento de Fala, Tool Calling e Síntese de Áudio em Spring Boot + Spring AI** — desenvolvida para o desafio *"Desenvolvendo sua API Inteligente com Reconhecimento de Fala e Spring Boot"* da **Digital Innovation One (DIO)**, evoluída com arquitetura de produção, auditoria de IA, validações RFC 7807 (`ProblemDetail`), Swagger UI, testes automatizados offline e pipeline CI/CD.

---

## 🧠 Visão Geral da Arquitetura

A aplicação implementa um pipeline **multimodal completo de ponta a ponta**: recebe comandos de voz (ou texto), transcreve o áudio em português brasileiro via **Spring AI `TranscriptionModel` (Whisper)**, interpreta a intenção do usuário com **`ChatClient` + Tool Calling (`@Tool`)** acionando regras financeiras reais sobre **PostgreSQL/H2**, registra cada ação na camada de **Auditoria (`AuditLog`)** e devolve a resposta em texto + áudio sintetizado em MP3 via **Spring AI `SpeechModel` (TTS)**.

```text
                       ┌────────────────────────────────────────────────────────────┐
                       │                 FLUXO MULTIMODAL SPRING AI                 │
                       └────────────────────────────────────────────────────────────┘

  [🎙️ Áudio MP3/M4A/WAV]                                                 [💬 Texto JSON]
            │                                                                   │
            ▼                                                                   │
  POST /api/assistant/voice                                          POST /api/assistant/chat
            │                                                                   │
            ▼                                                                   │
  ┌─────────────────────────┐                                                   │
  │  TranscriptionModel     │ (OpenAI Whisper - pt-BR)                          │
  │  Áudio ──► Texto        │                                                   │
  └────────────┬────────────┘                                                   │
               └──────────────────────────────┬─────────────────────────────────┘
                                              ▼
                       ┌──────────────────────────────────────────────┐
                       │         Spring AI ChatClient (GPT)           │
                       │    System Prompt + @Tool Function Calling    │
                       └──────────────────────┬───────────────────────┘
                                              │
          ┌───────────────────┬───────────────┴───────────────┬──────────────────────┐
          ▼                   ▼                               ▼                      ▼
  registrarTransacao   consultarSaldoEResumo    consultarGastosPorCategoria   verificarAlertaOrcamento
          │                   │                               │                      │
          └───────────────────┴───────────────┬───────────────┴──────────────────────┘
                                              ▼
                       ┌──────────────────────────────────────────────┐
                       │  TransactionService + AuditService (JPA)     │
                       │     PostgreSQL (Prod/Docker) │ H2 (Test)     │
                       └──────────────────────┬───────────────────────┘
                                              │
                                              ▼
                       ┌──────────────────────────────────────────────┐
                       │     SpeechModel (OpenAI TTS - MP3)           │
                       │     Texto ──► Áudio MP3 + JSON Response      │
                       └──────────────────────────────────────────────┘
```

---

## ✨ Evoluções Implementadas sobre o Projeto Base da DIO

Tomando como base oficial o módulo [`05-spring-ai`](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/tree/main/05-spring-ai) da DIO, este repositório acrescenta evoluções voltadas para ambientes reais de produção:

1. **Pipeline Multimodal Flexível (Voz JSON+MP3, Voz MP3 Direto e Chat Texto):**
   - `POST /api/assistant/voice`: retorna JSON completo contendo o texto transcrito, a resposta textual do assistente, o áudio MP3 em Base64 e metadados (`audioContentType`, `audioSizeBytes`, `timestamp`).
   - `POST /api/assistant/voice/audio`: retorna diretamente o stream binário `audio/mpeg` pronto para reprodução/download.
   - `POST /api/assistant/chat`: permite testar todo o fluxo de IA + Tool Calling diretamente via JSON ou Swagger sem precisar gravar áudio.
2. **4 Ferramentas Financeiras Reais no Tool Calling (`FinancialTools`):**
   - `registrarTransacao(descricao, valor, tipo, categoria)`: cria receitas (`INCOME`) ou despesas (`EXPENSE`) com validação de valor positivo e categorização automática (`ALIMENTACAO`, `TRANSPORTE`, `MORADIA`, `LAZER`, `SAUDE`, `OUTROS`).
   - `consultarSaldoEResumo()`: calcula total de receitas, total de despesas, saldo líquido atual, percentual comprometido da renda e distribuição por categoria.
   - `consultarGastosPorCategoria(categoria)`: filtra e soma despesas de uma categoria específica com resolução semântica em português natural.
   - `verificarAlertaOrcamento(limiteMensal)`: analisa se os gastos ultrapassaram **80% (`WARNING_80`)** ou **100% (`EXCEEDED_100`)** do teto mensal e entrega recomendações práticas.
3. **Validações, Tratamento Global de Erros e Auditoria de IA:**
   - Bean Validation (`@NotBlank`, `@Positive`, `@NotNull`) nos DTOs de entrada.
   - `@RestControllerAdvice` (`GlobalExceptionHandler`) retornando respostas padronizadas **RFC 7807 (`ProblemDetail`)**.
   - Entidade `AuditLog` e serviço `AuditService` persistindo cada comando interpretado pela IA, ferramenta acionada, argumentos, resultado, status e timestamp — consultável em `GET /api/audit-logs`.
4. **Resiliência, Observabilidade e Testes 100% Offline:**
   - Configuração segura por variáveis de ambiente (`OPENAI_API_KEY=${OPENAI_API_KEY:sk-placeholder}`) sem credenciais hardcoded.
   - Perfil `test` com banco **H2 em memória**, garantindo que `mvn clean test` e o **GitHub Actions CI (`mvn clean verify`)** executem 100% offline sem chave OpenAI ou Docker ativo.
   - Documentação interativa **Swagger UI / OpenAPI 3** via `springdoc-openapi-starter-webmvc-ui`.

---

## 🔌 Endpoints REST

| Método | Endpoint | Descrição |
| :--- | :--- | :--- |
| `POST` | `/api/assistant/voice` | Recebe arquivo `audio` (`multipart/form-data`), transcreve, executa Tools e retorna JSON + áudio MP3 Base64 |
| `POST` | `/api/assistant/voice/audio` | Recebe arquivo `audio` (`multipart/form-data`) e retorna o arquivo `audio/mpeg` sintetizado diretamente |
| `POST` | `/api/assistant/chat` | Processa comando financeiro em texto natural via JSON (`{"message": "..."}`) com Tool Calling |
| `GET` | `/api/transactions` | Lista transações com filtros opcionais `?type=INCOME\|EXPENSE&category=ALIMENTACAO` |
| `POST` | `/api/transactions` | Cadastra manualmente uma receita ou despesa com Bean Validation |
| `GET` | `/api/transactions/summary` | Retorna balanço consolidado (receitas, despesas, saldo líquido, % comprometido e gastos por categoria) |
| `GET` | `/api/transactions/categories/{category}` | Retorna total gasto e lista de despesas da categoria informada |
| `GET` | `/api/transactions/budget-alert?monthlyLimit=2500` | Analisa o teto mensal e retorna status (`OK`, `WARNING_80`, `EXCEEDED_100`) + recomendações |
| `GET` | `/api/audit-logs` | Lista os últimos 50 registros de auditoria de comandos de IA e ferramentas executadas |
| `GET` | `/swagger-ui.html` | Interface interativa Swagger UI para testar todos os endpoints |

---

## 💬 Exemplos de Comandos Suportados (Voz ou Texto)

```json
// 1. Registrar despesa com categorização automática
POST /api/assistant/chat
{ "message": "Gastei 120 reais no supermercado hoje" }

// 2. Registrar receita
POST /api/assistant/chat
{ "message": "Recebi 4500 reais do meu salário mensal" }

// 3. Consultar gastos por categoria
POST /api/assistant/chat
{ "message": "Quanto gastei com alimentação até agora?" }

// 4. Consultar saldo e percentual comprometido
POST /api/assistant/chat
{ "message": "Qual é o meu saldo atual e resumo financeiro?" }

// 5. Verificar alerta de orçamento mensal
POST /api/assistant/chat
{ "message": "Verifique meu alerta de orçamento considerando um limite mensal de 2000 reais" }
```

Exemplo enviando arquivo de áudio via `curl`:

```bash
curl -X POST http://localhost:8080/api/assistant/voice \
  -F "audio=@comando-gasto.m4a"
```

---

## 🚀 Como Executar Localmente e via Docker

### Pré-requisitos
- **Java 21+**
- **Maven 3.9+**
- **Docker & Docker Compose** (para PostgreSQL local)
- **Chave da OpenAI (`OPENAI_API_KEY`)** apenas para chamadas reais de IA (os testes automatizados rodam 100% offline).

### 1. Subir o PostgreSQL com Docker Compose
```bash
docker compose up -d
```

### 2. Configurar a chave da OpenAI e iniciar a API
```bash
# Linux / macOS
export OPENAI_API_KEY="sua-chave-openai"
mvn spring-boot:run

# Windows PowerShell
$env:OPENAI_API_KEY="sua-chave-openai"
mvn spring-boot:run
```

### 3. Acessar a documentação interativa (Swagger UI)
Abra no navegador:
👉 `http://localhost:8080/swagger-ui.html`

### 4. Executar a suíte de testes automatizados (100% offline com H2)
```bash
mvn clean test
```

---

## 🧪 Testes Automatizados & CI/CD

- **`TransactionServiceTest`** (JUnit 5 + Mockito): valida categorização automática, bloqueio de valores negativos/zero, cálculo de receitas/despesas/saldo/percentual comprometido, consolidação por categoria e alertas de orçamento em 80% (`WARNING_80`) e 100% (`EXCEEDED_100`).
- **`FinancialToolsTest`** (JUnit 5 + Mockito): valida cada `@Tool` exposto ao LLM, resolução de categorias em linguagem natural e persistência obrigatória de trilha de auditoria (`SUCCESS` e `ERROR`).
- **`VoiceBudgetIntegrationTest`** (`@SpringBootTest` + `MockMvc` + H2): valida o fluxo HTTP completo de criação, filtragem, resumo consolidado e resposta padronizada `ProblemDetail` (HTTP 400) em falhas de validação.
- **GitHub Actions (`.github/workflows/maven-ci.yml`)**: executa `mvn -B clean verify` automaticamente a cada push e pull request na branch `main`.

---

## 📚 O que foi aprendido no Desafio

- **Arquitetura Multimodal com Spring AI:** integração coesa entre `TranscriptionModel` (Whisper), `ChatClient` (LLM com System Prompt externo em `.st`) e `SpeechModel` (TTS) em um único fluxo reativo ao usuário.
- **Function / Tool Calling Declarativo (`@Tool` e `@ToolParam`):** como expor regras de negócio determinísticas ao LLM para evitar alucinações em cálculos financeiros e garantir persistência transacional real.
- **Engenharia de Software em APIs com IA:** importância de auditoria (`AuditLog`) para rastrear decisões da IA, validações defensivas contra parâmetros inválidos gerados pelo modelo, tratamento uniforme de erros com `ProblemDetail` e isolamento de testes offline com H2 + Mockito para manter pipelines CI/CD rápidos e determinísticos.

---

## 👨‍💻 Autor

Desenvolvido por **Lucas Rocha** — [GitHub](https://github.com/lcszero44-cell)
