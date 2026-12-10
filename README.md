# 💻 Sistema de Chamados de TI

Aplicação full stack para abertura, acompanhamento e resolução de chamados de suporte técnico — com fluxo de atendimento, prazos (SLA) por prioridade, histórico auditável e controle de acesso por perfil.

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F) ![React](https://img.shields.io/badge/React-19-61DAFB) ![TypeScript](https://img.shields.io/badge/TypeScript-7-3178C6) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1) [![CI](https://github.com/allantavaress/sistema-de-chamados/actions/workflows/ci.yml/badge.svg)](https://github.com/allantavaress/sistema-de-chamados/actions/workflows/ci.yml)

📄 **[Documentação completa em PDF](docs/Sistema-de-Chamados-Documentacao.pdf)**: arquitetura, fluxo de atendimento, modelo de dados, API e segurança em 9 páginas.

![Painel da equipe de suporte](docs/screenshots/painel.png)

## 🖼️ Telas

| Detalhe do chamado (visão do técnico) | Lista com filtros e prazos |
|---|---|
| ![Detalhe do chamado com linha do tempo e nota interna](docs/screenshots/chamado.png) | ![Lista de chamados](docs/screenshots/chamados.png) |
| **Tema escuro automático** | **Gestão de usuários (admin)** |
| ![Painel no tema escuro](docs/screenshots/painel-escuro.png) | ![Gestão de usuários](docs/screenshots/usuarios.png) |
| **Login** | **Celular (visão do cliente)** |
| ![Tela de login](docs/screenshots/login.png) | <img src="docs/screenshots/mobile.png" alt="Chamado resolvido no celular, aguardando confirmação do cliente" width="260"> |

## 🚀 Funcionalidades

**Para quem abre chamados (cliente)**
- Cadastro e login por CPF (com validação dos dígitos verificadores) e senha forte
- Abertura de chamados com categoria, prioridade e descrição
- Acompanhamento em linha do tempo: mensagens da equipe e cada mudança de status
- Responder quando a equipe pede informação (o chamado volta sozinho para a fila)
- Confirmar a solução ou reabrir o chamado se o problema continuar

**Para a equipe de suporte (técnico e administrador)**
- Painel com indicadores: chamados em aberto, fora do prazo, atribuídos a mim, sem técnico e tempo médio de resolução
- Lista com busca, filtros combináveis (status, prioridade, categoria, atribuição, atrasados), ordenação e paginação — tudo na URL, dá para compartilhar o link
- Assumir chamados, transferir para outro técnico e alterar prioridade (o prazo é recalculado)
- **Notas internas**, visíveis só para a equipe
- Fluxo de status validado no servidor (ver abaixo)

**Para o administrador**
- Gestão de usuários: cadastrar técnicos/admins, mudar perfil, desativar contas e redefinir senhas
- Uma conta desativada perde o acesso **na hora**, mesmo com login ativo

### Prazos (SLA) por prioridade

| Prioridade | Prazo para resolver |
|---|---|
| Crítica | 4 horas |
| Alta | 8 horas |
| Média | 24 horas |
| Baixa | 72 horas |

### Fluxo de status

```
 ABERTO ──► EM ANDAMENTO ◄──► AGUARDANDO CLIENTE
   │             │                    │
   ▼             ▼                    ▼
CANCELADO    RESOLVIDO ◄──────────────┘
                 │  ▲ (reabrir)
                 ▼  │
              FECHADO  (confirmado pelo solicitante)
```

O back-end é a única fonte da verdade: ele valida cada transição pelo perfil do usuário e devolve ao front-end quais ações estão disponíveis — os botões da tela vêm daí.

## 🛠️ Tecnologias

| Camada | Stack |
|---|---|
| Back-end | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Security, OAuth2 Resource Server/JWT, Validation, Actuator), Flyway, springdoc-openapi |
| Banco | PostgreSQL 17 |
| Front-end | React 19, TypeScript, Vite, React Router, TanStack Query, Lucide Icons |
| Testes | JUnit 5, MockMvc, PostgreSQL embutido (sem Docker) |
| Infra | Docker Compose, Nginx, GitHub Actions |

## 📌 Como executar

### Opção 1 — Docker (recomendado)

Pré-requisito: [Docker](https://www.docker.com/) instalado.

```bash
git clone https://github.com/allantavaress/sistema-de-chamados.git
cd sistema-de-chamados
cp .env.example .env        # edite DB_PASSWORD, JWT_SECRET e os dados do admin
docker compose up -d --build
```

Acesse **http://localhost:8080**. Para já entrar com dados de exemplo, coloque `SPRING_PROFILES_ACTIVE=demo` no `.env` antes de subir.

### Opção 2 — Desenvolvimento local (sem instalar PostgreSQL)

Pré-requisitos: **Java 21** e **Node.js 20+**. O back-end sobe um PostgreSQL embutido e cria dados de demonstração.

```bash
# Terminal 1 — API em http://localhost:8080
cd backend
./mvnw spring-boot:test-run        # no Windows: mvnw.cmd spring-boot:test-run

# Terminal 2 — Front-end em http://localhost:5173
cd frontend
npm install
npm run dev
```

> A porta 8080 já está em uso? Rode a API com `-Dspring-boot.run.arguments=--server.port=8081` e crie `frontend/.env.local` com `API_PROXY=http://localhost:8081`.

### Opção 3 — Com o seu próprio PostgreSQL

```bash
cd backend
DB_URL=jdbc:postgresql://localhost:5432/chamados DB_USER=postgres DB_PASSWORD=suasenha \
JWT_SECRET=uma-chave-com-pelo-menos-32-caracteres ADMIN_CPF=52998224725 ADMIN_SENHA=Admin1234 \
./mvnw spring-boot:run
```

As tabelas são criadas automaticamente pelo Flyway.

### Contas de demonstração (perfil `demo`)

Senha de todas: `Demo@1234`

| Perfil | CPF |
|---|---|
| Administrador | 529.982.247-25 |
| Técnico | 111.444.777-35 |
| Cliente | 123.456.789-09 |

## 📖 Documentação da API

Com o back-end rodando, acesse **http://localhost:8080/swagger-ui.html**. Faça login em `POST /api/auth/login` e cole o token no botão **Authorize**.

Principais rotas:

| Método | Rota | Quem |
|---|---|---|
| `POST` | `/api/auth/login` · `/api/auth/registro` | público |
| `GET` | `/api/dashboard` | logado |
| `GET` `POST` | `/api/chamados` | logado (cliente vê só os seus) |
| `GET` | `/api/chamados/{id}` | dono ou equipe |
| `POST` | `/api/chamados/{id}/transicoes` · `/comentarios` | conforme o fluxo |
| `POST` `PUT` | `/api/chamados/{id}/assumir` · `/tecnico` · `/prioridade` | equipe |
| `GET` `POST` `PATCH` | `/api/usuarios` | admin |

Erros seguem o padrão [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`), com os erros de cada campo em `erros`.

## 🧪 Testes

```bash
cd backend && ./mvnw test          # 31 testes, contra um PostgreSQL real embutido
cd frontend && npm run lint && npm run build
```

Os testes de integração cobrem o fluxo completo de um chamado, permissões (cliente não vê chamado alheio, não cria nota interna, não faz transição de técnico), validações, bloqueio de login por força bruta e desativação de contas. O GitHub Actions roda tudo a cada push.

## 🔒 Segurança

- Senhas com **BCrypt**; política mínima de 8 caracteres com letras e números
- Autenticação **JWT (HS256)** stateless; a chave vem de `JWT_SECRET` (nada fixo no código)
- Cadastro público cria **apenas clientes** — técnicos e administradores só pelo admin
- Autorização checada **no servidor** em toda operação; chamado de outra pessoa responde 404 (não revela que existe)
- Bloqueio de login após 5 tentativas erradas (15 min) e resposta com tempo constante para CPF inexistente
- Conta desativada perde acesso imediatamente; sempre resta ao menos um administrador ativo
- Bloqueio otimista (`@Version`) contra edições simultâneas no mesmo chamado
- Cabeçalhos de segurança no Nginx e container rodando sem root

## 📂 Estrutura

```
├── backend/                     API Spring Boot
│   ├── src/main/java/br/com/chamados/
│   │   ├── auth/                login, cadastro, JWT, bloqueio de tentativas
│   │   ├── chamado/             domínio, fluxo de status, regras e API de chamados
│   │   ├── dashboard/           indicadores do painel
│   │   ├── usuario/             usuários e perfis
│   │   ├── comum/               validação de CPF, erros padronizados, paginação
│   │   └── config/              segurança, OpenAPI, admin inicial, dados demo
│   ├── src/main/resources/db/migration/   migrações Flyway
│   └── src/test/                testes + modo dev com PostgreSQL embutido
├── frontend/                    React + TypeScript (Vite)
│   └── src/{api,auth,components,lib,pages}
├── docker-compose.yml
└── .github/workflows/ci.yml
```

## ⚙️ Variáveis de ambiente

| Variável | Descrição | Padrão |
|---|---|---|
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | Conexão com o PostgreSQL | `localhost:5432/chamados` |
| `JWT_SECRET` | Chave dos tokens (≥ 32 caracteres) | aleatória a cada início |
| `JWT_EXPIRACAO` | Validade do login | `8h` |
| `ADMIN_NOME` / `ADMIN_CPF` / `ADMIN_SENHA` | Cria o primeiro administrador | — |
| `CORS_ORIGENS` | Origens extras permitidas (só se o front ficar em outro domínio) | — |
| `SPRING_PROFILES_ACTIVE` | `demo` popula o banco vazio com exemplos | — |
