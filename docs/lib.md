# Bibliotecas e ferramentas do Ariel

A fonte das versões é o `pom.xml`.

| Componente | Versão | Finalidade |
| --- | --- | --- |
| Spring Boot (`webmvc`, `test`) | 4.2.0 | Aplicação e testes |
| Spring Modulith (`core`, `test`) | 2.2.0 | Fronteiras entre módulos |
| JaCoCo | 0.8.16 | Cobertura mínima de 70% das linhas por classe |
| PostgreSQL com `btree_gist` | 16 | Banco; a extensão impede vigências sobrepostas |
| `lizard` | 1.26.1, em `scripts/ci/requisitos-metricas.txt` | Métricas informativas da CI completa |

As regras de negócio usam só a biblioteca padrão do Java 21.
