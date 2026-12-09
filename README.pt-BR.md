# CVnoAlvo — Showcase

**[🇺🇸 English version](./README.md)**

> Esta é uma vitrine curada do [CVnoAlvo](https://cvnoalvo.com.br), uma
> plataforma de adequação de currículos para o mercado de trabalho
> brasileiro, construída e operada em produção por mim. O repositório de
> produção e o de infraestrutura são privados por motivos de segurança; este
> repositório existe para compartilhar arquitetura, decisões e trechos de
> código selecionados com recrutadores e times de contratação.

## O que o CVnoAlvo faz

O CVnoAlvo adapta o currículo do usuário a uma vaga específica usando LLM —
reescrevendo, reordenando e resumindo conteúdo real, nunca inventando
experiência, skill ou métrica que o usuário não tem. O produto guia o
usuário pela construção de um perfil base reutilizável, pelo entendimento
do que a vaga realmente exige, por um score de aderência com evidência
antes de confirmar a geração, e por uma revisão final antes da exportação —
em produção, com usuários pagantes reais no mercado de trabalho brasileiro.

## Stack

- **Backend:** Java 21, Spring Boot 4 (OAuth2 Authorization Server + Resource Server, JPA, Flyway)
- **Frontend:** Next.js (App Router), TypeScript
- **Dados:** PostgreSQL (gerenciado), Redis (gerenciado)
- **Infra:** containerizada, atrás de CDN/WAF — ver [nota abaixo](#o-que-intencionalmente-não-está-aqui)
- **Observabilidade:** métricas, logs estruturados, probes externos de uptime
- **Pagamentos:** Stripe + Pix

Ver [`ARCHITECTURE.md`](./ARCHITECTURE.md) (em inglês) pra visão de 1 página
com diagrama de fluxo.

## Decisões de arquitetura

Ver [`docs/`](./docs) para 11 ADRs sanitizados cobrindo anti-alucinação,
fluxo de produto, arquitetura de LLM, política de quota, estratégia de
testes e decisões de qualidade de código.

## Trechos de código

Ver [`code-samples/`](./code-samples) para trechos selecionados e
autocontidos ilustrando padrões usados no código real (não é copiar e colar
direto — adaptado pra funcionar fora do contexto completo do projeto).

## O que intencionalmente não está aqui

Configs de infra (`docker-compose`, regras de proxy reverso, detalhes da VPS),
segredos, internals do pipeline de CI/CD, e qualquer coisa que ajudasse a
mapear a superfície de ataque do sistema em produção.
