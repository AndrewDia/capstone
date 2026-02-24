# Capstone AI Assistant

A RAG-powered IT assistant built with Spring AI that answers company policy questions using internal documents.

## Technologies

| Layer | Technology |
|---|---|
| Backend | Java 25, Spring Boot 3.5, Spring AI 2.0.0-M2 |
| LLM | OpenAI GPT-4o |
| Vector Store | PostgreSQL + pgvector |
| RAG | Spring AI `QuestionAnswerAdvisor` |
| Tool Calling | Spring AI `@Tool` |
| Evaluation | LLM-as-judge + `FactCheckingEvaluator` + `RelevancyEvaluator` |
| Frontend | Vanilla HTML/CSS/JS |

## Prerequisites

- Java 25+
- Docker (for pgvector)
- OpenAI API key

## Setup

1. Set your OpenAI API key in `src/main/resources/application.properties`:
   ```properties
   spring.ai.openai.api-key=${OPENAI_API_KEY}
   ```

2. Place PDF policy documents in `src/main/resources/docs/`

3. Start the database:
   ```bash
   docker compose up -d
   ```

4. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```

5. Open `http://localhost:8080`

## How it works

On startup, `IngestionService` reads all PDFs from `docs/`, splits them into chunks, embeds them, and stores them in pgvector.

Each chat request:
1. `QuestionAnswerAdvisor` searches pgvector for relevant document chunks (similarity ≥ 0.75)
2. Relevant chunks are injected into the prompt as context
3. The LLM answers using company documents + available tools
4. The UI shows which tools were called and whether the answer came from internal documents

## Tools available

| Tool | Description |
|---|---|
| `getCurrentDate()` | Returns today's date |
| `getAssetAge(type)` | Returns age of employee's IT asset (mocks DB call) |
| `getEmployeeName()` | Returns employee's full name (mocks DB call) |

## Evaluation

Click **⭐ Evaluate** on any response to run three evaluators:
- **LLM-as-judge**: scores accuracy, relevance, clarity (1–5) with feedback
- **FactCheckingEvaluator**: checks for hallucinations
- **RelevancyEvaluator**: checks if the answer addresses the question
