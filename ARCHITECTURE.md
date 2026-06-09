# Documento Arquitetural — AgroSat Monitor
**FIAP Global Solution 2026 | SOA — ODS 9**

---

## 1. Visão Geral

O AgroSat Monitor é uma plataforma de monitoramento agrícola inteligente baseada em arquitetura de microsserviços (SOA). A solução integra dados climáticos reais de APIs públicas, calcula índices de saúde da vegetação e gera alertas automatizados para produtores rurais, reduzindo perdas por eventos climáticos adversos.

---

## 2. Problema Abordado

O agronegócio brasileiro enfrenta perdas anuais bilionárias por falta de monitoramento inteligente em tempo real. Eventos como ondas de calor, secas e estresse hídrico são detectáveis por satélite com antecedência, mas a infraestrutura de dados satelitais é cara e inacessível para pequenos e médios produtores. O AgroSat democratiza esse acesso usando APIs públicas gratuitas.

---

## 3. Diagrama de Arquitetura

```
Cliente (curl / Postman / Browser)
             │
             │  HTTP + X-API-Key header
             ▼
┌─────────────────────────────────┐
│         API GATEWAY             │
│           :8080                 │
│                                 │
│  ┌─────────────────────────┐    │
│  │ ApiKeyFilter (Servlet)  │    │
│  │ Valida X-API-Key antes  │    │
│  │ de qualquer controller  │    │
│  └─────────────────────────┘    │
│                                 │
│  GatewayController              │
│  (proxy reverso manual)         │
└───────┬─────────────┬───────────┘
        │             │
        │ HTTP        │ HTTP
        ▼             ▼
┌──────────────┐  ┌──────────────────────────────┐
│  SATELLITE   │  │        ALERT SERVICE          │
│   SERVICE    │  │            :8082              │
│    :8081     │  │                               │
│              │  │  AlertService                 │
│ Satellite    │◄─│  └─ chama satellite-service   │
│ DataService  │  │  └─ aplica regras de risco    │
│ └─ Open-Meteo│  │  └─ gera alertas detalhados   │
│ └─ NDVI model│  │  └─ fallback se offline       │
└──────┬───────┘  └──────────────────────────────┘
       │
       │ HTTPS
       ▼
┌─────────────────┐
│  Open-Meteo API │
│ (externa, real) │
│ temp, humidity, │
│ precipitation   │
└─────────────────┘
```

---

## 4. Componentes e Responsabilidades

### 4.1 api-gateway (:8080)
- **Responsabilidade:** Ponto de entrada único, autenticação, roteamento
- **Componentes:** `ApiKeyFilter`, `GatewayController`, `AppConfig`
- **Segurança:** Filtro Servlet valida API Key antes de qualquer requisição
- **Fallback:** Retorna `503` com mensagem clara se downstream indisponível

### 4.2 satellite-service (:8081)
- **Responsabilidade:** Coleta e fornecimento de dados satelitais/climáticos
- **Componentes:** `SatelliteDataService`, `SatelliteController`
- **Integração externa:** Open-Meteo API (temperatura, umidade, precipitação reais)
- **NDVI:** Modelo estatístico baseado em correlação clima-vegetação (NDVI real requer imagens Sentinel-2)
- **Fallback:** Se Open-Meteo indisponível, usa valores climáticos médios regionais

### 4.3 alert-service (:8082)
- **Responsabilidade:** Análise de risco e geração de alertas
- **Componentes:** `AlertService`, `AlertController`
- **Comunicação:** Chama `satellite-service` via HTTP REST
- **Fallback:** Dados internos pré-configurados se `satellite-service` offline
- **Classificação:** Motor de regras para NDVI, temperatura e umidade

---

## 5. Fluxo da Solução

```
1. Cliente envia GET /gateway/alerts/analyze/all
   com header X-API-Key: agrosat-public-key-2026

2. ApiKeyFilter valida a chave → autorizado

3. GatewayController faz proxy para
   alert-service:8082/api/v1/alerts/analyze/all

4. AlertService chama satellite-service:8081/api/v1/satellite/farms

5. SatelliteDataService chama Open-Meteo API
   para cada fazenda (lat/lon) → recebe temp, humidity, precipitation reais

6. SatelliteDataService calcula NDVI e classifica vegetação
   → retorna lista de SatelliteData

7. AlertService aplica motor de regras:
   - NDVI < 0.2  → alerta CRITICAL
   - NDVI < 0.5  → alerta MEDIUM
   - Temp > 38°C → alerta HIGH
   - Umid < 30%  → alerta HIGH

8. Retorna FarmAnalysis com lista de alertas e risco geral

9. Gateway repassa resposta ao cliente
```

---

## 6. Comunicação Entre Serviços

| Origem | Destino | Tipo | Protocolo |
|---|---|---|---|
| Cliente | api-gateway | Síncrona | HTTP REST |
| api-gateway | satellite-service | Síncrona | HTTP REST |
| api-gateway | alert-service | Síncrona | HTTP REST |
| alert-service | satellite-service | Síncrona | HTTP REST |
| satellite-service | Open-Meteo | Síncrona | HTTPS REST |

### Estratégia de Retry/Fallback
- **alert-service → satellite-service:** Se falhar, usa dataset de fallback interno (dados simulados realistas)
- **satellite-service → Open-Meteo:** Se falhar, usa valores climáticos médios por região
- **gateway → qualquer serviço:** Retorna `503 SERVICE_UNAVAILABLE` com mensagem clara ao cliente

---

## 7. Segurança

| Camada | Mecanismo | Implementação |
|---|---|---|
| Autenticação | API Key | Header `X-API-Key` validado por `ApiKeyFilter` |
| Autorização | Allowlist | Lista de chaves válidas no `application.yml` |
| Endpoints públicos | Bypass explícito | `/swagger-ui`, `/actuator/health` liberados |
| Comunicação interna | Rede local | Serviços se comunicam em localhost (em prod: VPC privada) |

> **Em produção:** as API Keys seriam armazenadas em HashiCorp Vault ou AWS Secrets Manager, não no `application.yml`.

---

## 8. Padronização de Erros

Todos os serviços usam o mesmo envelope `ApiResponse<T>`:

```json
{
  "success": false,
  "message": "Descrição humana do erro",
  "errorCode": "CODIGO_MAQUINA",
  "timestamp": "2026-06-09T14:30:00"
}
```

| Código HTTP | errorCode | Situação |
|---|---|---|
| 400 | `MISSING_PARAMETER` | Parâmetro obrigatório ausente |
| 400 | `INVALID_PARAMETER_TYPE` | Tipo inválido (ex: texto em campo numérico) |
| 401 | `MISSING_API_KEY` | Header X-API-Key não enviado |
| 403 | `INVALID_API_KEY` | Chave inválida ou revogada |
| 503 | `SERVICE_UNAVAILABLE` | Serviço downstream indisponível |
| 500 | `INTERNAL_ERROR` | Erro inesperado (ver logs) |

---

## 9. Observabilidade

- **Logs estruturados:** Timestamp, thread, nível, classe e mensagem em todos os serviços
- **Prefixo nos logs:** `[api-gateway]`, `[satellite-service]`, `[alert-service]` facilitam correlação
- **Health check:** `GET /actuator/health` em cada serviço (porta própria)
- **Métricas:** Spring Actuator em `/actuator/metrics`
- **Rastreabilidade:** Cada operação logada com identifiers (farmId, lat/lon, API Key parcial)

---

## 10. Escalabilidade e Resiliência

| Aspecto | Estratégia |
|---|---|
| **Escalabilidade horizontal** | Cada serviço é stateless → múltiplas instâncias sem conflito |
| **Resiliência** | Fallback em cada integração externa |
| **Descoberta de serviços** | Endereços configuráveis via `application.yml` (em prod: Kubernetes Service Discovery ou Eureka) |
| **Deploy independente** | Cada serviço tem seu próprio `pom.xml` e ciclo de deploy |
| **Evolução de API** | Versionamento via `/api/v1/` na URL |

---

## 11. Tecnologias Utilizadas

| Tecnologia | Versão | Papel |
|---|---|---|
| Java | 17 | Linguagem principal |
| Spring Boot | 3.2.5 | Framework de aplicação |
| Spring Web | 6.x | APIs REST |
| Spring Actuator | 3.2.5 | Observabilidade |
| SpringDoc OpenAPI | 2.5.0 | Swagger/documentação |
| Open-Meteo API | — | Dados climáticos reais (grátis, sem cadastro) |
| Lombok | latest | Redução de boilerplate |
| Maven | 3.8+ | Build e dependências |
