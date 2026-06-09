#  AgroSat Monitor
### FIAP — Global Solution 2026 | SOA — Arquitetura Orientada a Serviço
**ODS 9 — Indústria, Inovação e Infraestrutura**

---

##  O Problema

O agronegócio brasileiro representa ~25% do PIB nacional, mas ainda sofre com perdas evitáveis por falta de monitoramento inteligente. Secas, ondas de calor e estresse hídrico destroem safras que poderiam ser salvas com detecção antecipada. A falta de infraestrutura de monitoramento em tempo real impede decisões rápidas e precisas no campo.

##  A Solução

**AgroSat Monitor** é uma plataforma de monitoramento agrícola inteligente que integra dados reais de clima via API Open-Meteo (com arquitetura preparada para dados NDVI satelitais reais via Sentinel-2/Landsat) e aplica análise de risco automatizada, entregando alertas acionáveis para produtores rurais.

---

## Arquitetura

```
                         ┌──────────────────────────────────┐
                         │         API GATEWAY               │
                         │         porta :8080               │
                         │  • Autenticação por API Key       │
                         │  • Roteamento para serviços       │
                         │  • Tratamento de fallback         │
                         └──────────┬──────────┬─────────────┘
                                    │          │
               ┌────────────────────▼─┐   ┌───▼─────────────────────┐
               │   SATELLITE-SERVICE   │   │     ALERT-SERVICE        │
               │      porta :8081      │   │      porta :8082          │
               │                       │   │                           │
               │ • Coleta Open-Meteo   │◄──│ • Consome satellite-svc  │
               │ • Calcula NDVI        │   │ • Classifica riscos       │
               │ • Retorna dados brutos│   │ • Gera alertas detalhados │
               └──────────┬────────────┘   └───────────────────────────┘
                          │
               ┌──────────▼────────────┐
               │    Open-Meteo API     │
               │  (dados reais grátis) │
               └───────────────────────┘
```

### Serviços e Responsabilidades

| Serviço | Porta | Responsabilidade |
|---|---|---|
| `api-gateway` | 8080 | Autenticação (API Key), roteamento, fallback |
| `satellite-service` | 8081 | Coleta climática real (Open-Meteo) + modelo NDVI |
| `alert-service` | 8082 | Classificação de risco + geração de alertas |

---

## Segurança

- Autenticação via **API Key** no header `X-API-Key`
- Validação em filtro `ApiKeyFilter` antes de qualquer controller
- Endpoints `/swagger-ui`, `/actuator/health` são públicos
- Chaves de demonstração:
  - `agrosat-public-key-2026`
  - `fiap-gs-demo-key`

---

## Endpoints Principais

### Via API Gateway (porta 8080) — requer `X-API-Key`

| Método | Endpoint | Descrição |
|---|---|---|
| GET | `/gateway/satellite/farms` | Dados satelitais de todas as fazendas |
| GET | `/gateway/satellite/coordinates?lat=-15.79&lon=-47.88` | Dados por coordenada |
| GET | `/gateway/alerts/analyze/all` | Análise de risco de todas as fazendas |
| POST | `/gateway/alerts/analyze` | Análise de um payload de dados |
| GET | `/gateway/alerts/health-summary` | Resumo executivo de riscos |

### Swagger/OpenAPI
- Gateway: http://localhost:8080/swagger-ui.html
- Satellite: http://localhost:8081/swagger-ui.html
- Alert: http://localhost:8082/swagger-ui.html

---

## Como Executar

### Pré-requisitos
- Java 21+
- Maven 3.8+
- Conexão com internet (para Open-Meteo API)

### Passo a passo

```bash
# Clone o repositório
git clone https://github.com/[seu-usuario]/agrosat-monitor
cd agrosat-monitor

# Terminal 1 — satellite-service
cd satellite-service
mvn spring-boot:run

# Terminal 2 — alert-service
cd alert-service
mvn spring-boot:run

# Terminal 3 — api-gateway
cd api-gateway
mvn spring-boot:run
```

### Testando com curl

```bash
# Health check (sem autenticação)
curl http://localhost:8080/actuator/health

# Dados satelitais de todas as fazendas
curl -H "X-API-Key: agrosat-public-key-2026" \
     http://localhost:8080/gateway/satellite/farms

# Análise de risco completa
curl -H "X-API-Key: agrosat-public-key-2026" \
     http://localhost:8080/gateway/alerts/analyze/all

# Resumo executivo
curl -H "X-API-Key: agrosat-public-key-2026" \
     http://localhost:8080/gateway/alerts/health-summary

# Análise por coordenada (campo em Ribeirão Preto)
curl -H "X-API-Key: agrosat-public-key-2026" \
     "http://localhost:8080/gateway/satellite/coordinates?lat=-21.17&lon=-47.81&name=Fazenda%20Demo"

# Sem API Key — deve retornar 401
curl http://localhost:8080/gateway/satellite/farms
```

---

##  Lógica de Classificação de Risco

### NDVI (Índice de Vegetação)
| Valor | Status | Severidade |
|---|---|---|
| ≥ 0.5 | HEALTHY | — |
| 0.2 – 0.49 | STRESSED | MEDIUM |
| < 0.2 | CRITICAL | CRITICAL |

### Temperatura
| Valor | Severidade |
|---|---|
| > 38°C | HIGH |
| 35–38°C | MEDIUM |

### Umidade
| Valor | Severidade |
|---|---|
| < 30% | HIGH |

---

##  Resiliência e Fallback

- Se o `satellite-service` estiver offline, o `alert-service` usa dados de fallback internos e continua operando
- Se o `api-gateway` não conseguir alcançar um serviço downstream, retorna `503 Service Unavailable` com mensagem clara
- Todos os serviços possuem `/actuator/health` para health check

---

##  Observabilidade

- Logs estruturados com timestamps e nível de severidade em todos os serviços
- Prefixo de serviço nos logs: `[satellite-service]`, `[alert-service]`, `[api-gateway]`
- Health check: `GET /actuator/health`
- Métricas: `GET /actuator/metrics`

---

##  Alinhamento ODS

**ODS 9 — Indústria, Inovação e Infraestrutura:** Plataforma de infraestrutura digital conectada que usa dados satelitais reais para modernizar o monitoramento agrícola, reduzindo perdas e aumentando a resiliência do agronegócio.

---

##  Integrantes

| Nome | RM |
|
| Enzo Barbeli RM554272
| Felipe Santana RM554259

---

##  Tecnologias

- Java 21
- Spring Boot 3.2.5
- Spring Web (REST)
- Spring Actuator (observabilidade)
- SpringDoc OpenAPI 2.5 (Swagger)
- Open-Meteo API (dados climáticos reais, gratuita)
- Lombok
- Maven
