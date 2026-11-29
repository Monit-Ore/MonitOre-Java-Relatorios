# MonitOre-Java-Relatorios

Gera o PDF de processos da camada Ouro do MonitOre. O período é informado por
`--inicio` e `--fim` (`AAAA-MM-DD`, ambos inclusivos) e filtra as leituras antes
da montagem do relatório.

## Gerar o jar executável

Requer Java 21 e Maven:

```bash
mvn clean package
```

Resultado: `target/MonitOre-Relatorios.jar` (jar gordo, com todas as dependências).

## Uso

```bash
java -jar target/MonitOre-Relatorios.jar --ajuda

# Com o JSON entregue pelo backend do site
java -jar target/MonitOre-Relatorios.jar \
  --inicio=2026-11-01 --fim=2026-11-30 \
  --entrada=/caminho/historico_processos.json \
  --saida=/caminho/relatorio.pdf

# Modo autônomo: lê o histórico do S3
java -jar target/MonitOre-Relatorios.jar \
  --inicio=2026-11-01 --fim=2026-11-30 \
  --saida=/caminho/relatorio.pdf
```

Opções: `--entrada`, `--saida`, `--bucket`, `--prefixo` e `--ajuda`. Sem
`--bucket`, usa `MONITORE_BUCKET`, `S3_BUCKET` ou o bucket padrão; sem
`--prefixo`, usa `S3_PREFIXO_OURO`, `S3_PREFIX_GOLD` (legado) ou `ouro/`.
Credenciais AWS seguem o provedor padrão (variáveis de ambiente, perfil ou role
da instância).

O PDF mostra o período selecionado, a quantidade de leituras no período e, para
cada PC industrial, os processos com maior consumo de CPU e RAM e o horário da
última captura.

A integração com o botão do site está documentada em
`../MonitOre-website/docs/relatorios-java.md`.
