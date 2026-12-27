# Bibliotecas e ferramentas do Ariel

As versões vêm do `pom.xml` e do `frontend/package-lock.json`.

| Componente | Versão | Finalidade |
| --- | --- | --- |
| Spring Boot (`webmvc`, `security`, `validation`, `jdbc`, `flyway`, `rabbitmq`, `mail`, `actuator`) | 4.2.1 | Aplicação |
| Spring Modulith (`jdbc`, `events-api`, `test`) | 2.2.0 | Fronteiras entre módulos e registro de eventos |
| springdoc-openapi (`starter-webmvc-ui`) | 3.3.1 | Gera o OpenAPI do código e a página do Swagger, ligados só no perfil `dev` e no teste do contrato |
| GraphHopper | 11.1 | Rotas em estrada real, só com um extrato do OpenStreetMap |
| Bouncy Castle (`bcpkix`) | 1.87 | Certificado de mentira que assina o CT-e simulado |
| Micrometer com Prometheus | do Spring Boot | Métricas na porta de gestão |
| Esquemas do CT-e | 4.00, pacote `PL_CTe_400_RTC` | Validação do XML |
| JaCoCo | 0.8.16 | Cobertura mínima de 70% das linhas por classe |
| PostgreSQL com `btree_gist` | 16 | Banco; a extensão impede vigências sobrepostas |
| `lizard` | 1.26.1, em `scripts/ci/requisitos-metricas.txt` | Métricas informativas da CI completa |
| Angular, com Signal Forms | 22.3 | Front-end |
| Leaflet | 1.9.4 | Mapa |
| Wrangler e Playwright | em `frontend/package.json` | Publicação na Cloudflare e teste no navegador |
| RabbitMQ, Caddy e Mailpit | imagens em `infra/compose.producao.yaml` | Fila, HTTPS e e-mail da demonstração |

As regras de negócio usam só a biblioteca padrão do Java 21.
