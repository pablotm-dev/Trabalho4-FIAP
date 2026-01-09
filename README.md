# Feedback Platform - Tech Challenge Fase 4

Este projeto implementa uma plataforma de feedback utilizando Azure Functions com Java 17, seguindo uma arquitetura serverless na nuvem. A aplicação permite receber avaliações dos usuários, notificar administradores sobre feedbacks críticos e gerar relatórios semanais.

## Arquitetura

A solução é composta pelos seguintes componentes:

```
+------------------+     +------------------+     +------------------+     +------------------+
| SubmitAvaliacao  |     | NotifyCritical   |     | WeeklyReport     |     | GenerateWeekly   |
| Function         |     | Function         |     | Function         |     | ReportFunction   |
| (HTTP Trigger)   |     | (Queue Trigger)  |     | (Timer Trigger)  |     | (HTTP Trigger)   |
+--------+---------+     +--------+---------+     +--------+---------+     +--------+---------+
         |                        |                        |                        |
         v                        |                        v                        |
+------------------+              |              +------------------+               |
| Cosmos DB        |<-------------+              | Report Service   |<--------------+
| (feedbackdb)     |                             | (Estatísticas)   |
+------------------+                             +------------------+
         ^                                                |
         |                        +------------------+    |
         +----------------------->| Notification     |<---+
                                  | Service (Email)  |
                                  +--------+---------+
                                           |
                                           v
                                  +------------------+
                                  | SendGrid         |
                                  | (Envio de emails)|
                                  +------------------+
```

### Componentes

1. **Azure Functions**:
   - `SubmitAvaliacaoFunction`: Recebe avaliações via HTTP POST
   - `NotifyCriticalFunction`: Processa feedbacks críticos da fila
   - `WeeklyReportFunction`: Gera relatórios semanais automaticamente
   - `GenerateWeeklyReportFunction`: Permite gerar relatórios sob demanda via HTTP POST

2. **Azure Cosmos DB**: Armazena os feedbacks com partição por urgência

3. **Azure Service Bus Queue**: Fila para processamento assíncrono de feedbacks críticos

4. **SendGrid**: Serviço para envio de emails de notificação

5. **Application Insights**: Monitoramento da aplicação

6. **GitHub Actions**: Pipeline de CI/CD para deploy automatizado

## Como Executar Localmente

### Pré-requisitos

- Java 17
- Maven
- Azure Functions Core Tools
- Conta Azure com recursos configurados (ou emuladores locais)

### Configuração

1. Clone o repositório:
   ```
   git clone https://github.com/seu-usuario/feedback-platform.git
   cd feedback-platform
   ```

2. Configure o arquivo `local.settings.json` com suas credenciais:
   ```json
   {
     "IsEncrypted": false,
     "Values": {
       "AzureWebJobsStorage": "UseDevelopmentStorage=true",
       "FUNCTIONS_WORKER_RUNTIME": "java",
       "COSMOS_ENDPOINT": "https://your-cosmos-account.documents.azure.com:443/",
       "COSMOS_KEY": "your-cosmos-key",
       "COSMOS_DATABASE": "feedbackdb",
       "COSMOS_CONTAINER": "feedbacks",
       "SERVICEBUS_CONNECTION": "your-servicebus-connection-string",
       "SERVICEBUS_QUEUE": "critical-feedback",
       "SENDGRID_API_KEY": "your-sendgrid-api-key",
       "ADMIN_EMAILS": "admin1@example.com,admin2@example.com",
       "APPINSIGHTS_INSTRUMENTATIONKEY": "your-appinsights-instrumentation-key",
       "TIMEZONE": "America/Sao_Paulo"
     }
   }
   ```

3. Compile o projeto:
   ```
   mvn clean package
   ```

4. Execute localmente:
   ```
   mvn azure-functions:run
   ```

### Testando a API

#### Enviar uma avaliação positiva

```bash
curl -X POST http://localhost:7071/api/avaliacao \
  -H "Content-Type: application/json" \
  -d '{"descricao": "Ótimo atendimento!", "nota": 9}'
```

Exemplo de resposta (201 Created):
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "urgencia": "LOW",
  "createdAt": "2023-09-24T15:30:45.123Z"
}
```

#### Enviar uma avaliação crítica

```bash
curl -X POST http://localhost:7071/api/avaliacao \
  -H "Content-Type: application/json" \
  -d '{"descricao": "Serviço muito ruim, precisa melhorar urgentemente", "nota": 1}'
```

#### Gerar relatório semanal

```bash
curl -X POST http://localhost:7071/api/relatorio/semanal \
  -H "Content-Type: application/json"
```

Exemplo de resposta:
```json
{
  "generatedAt": "2023-09-24T15:35:10.123Z",
  "period": {
    "from": "2023-09-17T15:35:10.123Z",
    "to": "2023-09-24T15:35:10.123Z"
  },
  "totalFeedbacks": 5,
  "byUrgency": {
    "HIGH": 1,
    "MEDIUM": 2,
    "LOW": 2
  }
}
```

#### Acessar a função implantada na Azure

```bash
curl -X POST https://feedback-functions-fiap.azurewebsites.net/api/relatorio/semanal \
  -H "Content-Type: application/json"
```

## Configuração dos Recursos na Azure

### 1. Cosmos DB

1. Crie uma conta Cosmos DB com API for NoSQL
2. Crie um banco de dados chamado `feedbackdb`
3. Crie um container chamado `feedbacks` com partition key `/urgencia`

### 2. Service Bus

1. Crie um namespace do Service Bus
2. Crie uma fila chamada `critical-feedback`

### 3. SendGrid

1. Crie uma conta SendGrid
2. Gere uma API Key com permissões de envio de email

### 4. Application Insights

1. Crie um recurso Application Insights
2. Copie a chave de instrumentação

### 5. Function App

1. Crie uma Function App com runtime Java 17
2. Configure as variáveis de ambiente conforme o `local.settings.json`
3. Obtenha o perfil de publicação para o GitHub Actions

## CI/CD com GitHub Actions

O projeto inclui um workflow de GitHub Actions para build e deploy automático.

### Configuração do Secret

1. No seu repositório GitHub, vá para Settings > Secrets
2. Adicione um novo secret chamado `AZURE_FUNCTIONAPP_PUBLISH_PROFILE`
3. Cole o conteúdo do perfil de publicação da sua Function App

O workflow será executado automaticamente a cada push para a branch main.

## Monitoramento

A aplicação é monitorada através do Application Insights:

1. Acesse o portal Azure e navegue até o recurso Application Insights
2. Na seção "Monitoring", você pode visualizar:
   - Logs de execução das funções
   - Métricas de desempenho
   - Rastreamento de requisições
   - Falhas e exceções

## Relatório Semanal

O relatório semanal é gerado automaticamente todo domingo às 20:00 (horário de Brasília) e enviado por email para os administradores configurados.

Para testar manualmente:

1. **Via Portal Azure:**
   - Acesse o portal Azure
   - Navegue até sua Function App
   - Selecione a função `WeeklyReport`
   - Clique em "Run" para executar manualmente

2. **Via API HTTP:**
   - Utilize o endpoint `/api/relatorio/semanal` conforme os exemplos de CURL na seção "Testando a API"
   - Este endpoint permite gerar relatórios sob demanda a qualquer momento

## Segurança

- Não comite segredos no repositório
- Use o Key Vault para armazenar segredos em produção
- Considere implementar autenticação na API em ambientes de produção

## Demonstração

Para demonstrar o funcionamento da aplicação:

1. Envie alguns feedbacks via API (incluindo alguns críticos)
2. Mostre os registros no Cosmos DB
3. Verifique os emails de notificação para feedbacks críticos
4. Execute manualmente a função de relatório semanal
5. Mostre os logs no Application Insights
6. Demonstre o pipeline de CI/CD no GitHub Actions

## Estrutura do Projeto

```
src/main/java/br/com/pablo/techchallenge/
├── dto/
│   ├── CreateFeedbackRequest.java
│   └── CreateFeedbackResponse.java
├── functions/
│   ├── GenerateWeeklyReportFunction.java
│   ├── NotifyCriticalFunction.java
│   ├── SubmitAvaliacaoFunction.java
│   └── WeeklyReportFunction.java
├── model/
│   ├── Feedback.java
│   └── Urgency.java
├── repository/
│   ├── CosmosFeedbackRepository.java
│   └── FeedbackRepository.java
└── service/
    ├── FeedbackService.java
    ├── NotificationService.java
    └── ReportService.java
```
