# Gerenciador de Projetos

API REST para gerenciamento de projetos e tarefas, permitindo que usuários organizem seus projetos, acompanhem o andamento das atividades e controlem a conclusão de cada tarefa.

O sistema possui autenticação com JWT e controle de acesso, garantindo que cada usuário tenha acesso somente aos seus próprios projetos e tarefas.

Este projeto foi desenvolvido como projeto de portfólio, com foco em boas práticas de desenvolvimento Backend utilizando Java e Spring Boot.

---

# Funcionalidades

## Autenticação

- Cadastro de usuários
- Login com JWT
- Geração de Access Tokens
- Autenticação e autorização com Spring Security
- Isolamento de dados por usuário

## Projetos

- Criação de projetos
- Atualização de projetos
- Consulta de todos os projetos
- Consulta de projeto por ID
- Exclusão de projetos
- Conclusão de projetos mediante a conclusão de todas as tarefas relacionadas

## Tasks

- Criação de tarefas vinculadas a projetos
- Atualização de tarefas
- Consulta de todas as tarefas de um projeto
- Consulta de tarefa por ID
- Exclusão de tarefas
- Conclusão de tarefas
- Validação para impedir alterações em tarefas concluídas
- Validação de nomes únicos dentro do mesmo projeto

---

# Tecnologias

### Backend

- Java 21
- Spring Boot 4.1.2
- Spring Security
- Spring Data JPA
- Hibernate
- PostgreSQL
- JWT
- Bean Validation
- Maven

### Documentação

- Swagger / OpenAPI

### Testes

- JUnit 5
- Mockito
- MockMvc
- H2 Database

### Infraestrutura

- Docker
- Docker Compose

---

# Arquitetura

O projeto segue uma arquitetura em camadas:

```text
Controller
    ↓
Service
    ↓
Repository
    ↓
PostgreSQL
```

Também foram aplicadas boas práticas de desenvolvimento, como:

- DTOs para transferência de dados
- Separação de responsabilidades
- Validação de dados
- Tratamento global de exceções
- Controle de autorização baseado no usuário autenticado
- Regras de negócio implementadas na camada Service
- Testes unitários e de integração

---

# Executando o projeto localmente

## Clone o repositório

```bash
git clone https://github.com/Kaique-Nobre/gerenciador_projetos.git
cd gerenciador_projetos
```

## Configure as variáveis de ambiente

Configure as seguintes variáveis:

```env
JWT_SECRET=
DB_URL=
DB_USER=
DB_PASSWORD=
```

## Inicie o banco de dados

```bash
docker-compose up
```

## Execute a aplicação

Abra o projeto na IDE e execute a classe principal:

```text
GerenciadorProjetosApplication
```

---

# Documentação da API

Com a aplicação em execução, acesse:

```text
http://localhost:8080/swagger-ui.html
```

---

# Testes

O projeto possui testes unitários para as camadas Controller e Service, além de testes de integração utilizando MockMvc e banco de dados H2.

Para executar os testes:

```bash
./mvnw test
```

---

# Objetivos do Projeto

O Gerenciador de Projetos foi desenvolvido para consolidar conhecimentos em:

- Desenvolvimento de APIs REST
- Java e Spring Boot
- Spring Security e autenticação JWT
- Persistência com JPA/Hibernate
- PostgreSQL
- Docker e Docker Compose
- Arquitetura em camadas
- Implementação de regras de negócio
- Testes unitários e de integração
- Documentação de APIs com Swagger / OpenAPI
- Boas práticas de desenvolvimento Backend
