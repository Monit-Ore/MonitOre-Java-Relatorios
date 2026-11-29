package monitore;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Interpreta os argumentos da linha de comando do gerador de relatórios.
 *
 * Formatos aceitos:
 *   --inicio=2026-11-01 --fim=2026-11-30 --saida=/tmp/relatorio.pdf
 *   --inicio 2026-11-01 --fim 2026-11-30 --entrada=/tmp/historico_processos.json
 *
 * 'entrada' é opcional. Sem ela o histórico é lido do S3 (útil para executar o
 * jar sozinho em uma instância). Com ela, o backend Node repassa o JSON que já
 * leu da mesma camada Ouro usada pelo site.
 */
public final class ArgumentosRelatorio {
    private LocalDate inicio;
    private LocalDate fim;
    private Path entrada;
    private Path saida;
    private String bucket;
    private String prefixo;
    private boolean ajuda;

    public LocalDate getInicio() {
        return inicio;
    }

    public LocalDate getFim() {
        return fim;
    }

    public Path getEntrada() {
        return entrada;
    }

    public Path getSaida() {
        return saida;
    }

    public String getBucket() {
        return bucket;
    }

    public String getPrefixo() {
        return prefixo;
    }

    public boolean isAjuda() {
        return ajuda;
    }

    public static ArgumentosRelatorio parse(String[] args) {
        ArgumentosRelatorio cfg = new ArgumentosRelatorio();

        for (int i = 0; i < args.length; i++) {
            String argumento = args[i];
            String chave = argumento;
            String valorEmLinha = null;

            int igual = argumento.indexOf('=');
            if (igual > 0 && argumento.startsWith("--")) {
                chave = argumento.substring(0, igual);
                valorEmLinha = argumento.substring(igual + 1);
            }

            switch (chave) {
                case "--ajuda":
                case "-h":
                case "--help":
                    cfg.ajuda = true;
                    break;
                case "--inicio":
                    cfg.inicio = parseData(valor(args, i, valorEmLinha, chave), "início");
                    if (valorEmLinha == null) i++;
                    break;
                case "--fim":
                    cfg.fim = parseData(valor(args, i, valorEmLinha, chave), "fim");
                    if (valorEmLinha == null) i++;
                    break;
                case "--entrada":
                    cfg.entrada = Path.of(valor(args, i, valorEmLinha, chave));
                    if (valorEmLinha == null) i++;
                    break;
                case "--saida":
                    cfg.saida = Path.of(valor(args, i, valorEmLinha, chave));
                    if (valorEmLinha == null) i++;
                    break;
                case "--bucket":
                    cfg.bucket = valor(args, i, valorEmLinha, chave);
                    if (valorEmLinha == null) i++;
                    break;
                case "--prefixo":
                    cfg.prefixo = valor(args, i, valorEmLinha, chave);
                    if (valorEmLinha == null) i++;
                    break;
                default:
                    throw new IllegalArgumentException("Argumento desconhecido: " + argumento);
            }
        }

        if (!cfg.ajuda) {
            if (cfg.inicio == null || cfg.fim == null) {
                throw new IllegalArgumentException("Informe --inicio e --fim (AAAA-MM-DD).");
            }
            if (cfg.inicio.isAfter(cfg.fim)) {
                throw new IllegalArgumentException("A data de início não pode ser maior que a data de fim.");
            }
            if (cfg.saida == null) {
                cfg.saida = Path.of("relatorio-processos_" + cfg.inicio + "_a_" + cfg.fim + ".pdf");
            }
            if (cfg.bucket == null || cfg.bucket.isBlank()) {
                cfg.bucket = primeiroEnv("MONITORE_BUCKET", "S3_BUCKET", LeituraOuro.NOME_BUCKET);
            }
            if (cfg.prefixo == null || cfg.prefixo.isBlank()) {
                // S3_PREFIX_GOLD continua aceito para nao quebrar configuracoes antigas.
                cfg.prefixo = primeiroEnv("S3_PREFIXO_OURO", "S3_PREFIX_GOLD", LeituraOuro.PREFIXO_OURO);
            }
        }

        return cfg;
    }

    public static String uso() {
        return String.join(System.lineSeparator(),
                "Uso: java -jar MonitOre-Relatorios.jar --inicio=AAAA-MM-DD --fim=AAAA-MM-DD [opções]",
                "",
                "Opções:",
                "  --inicio=DATA       data inicial (inclusive)",
                "  --fim=DATA          data final (inclusive)",
                "  --entrada=ARQUIVO   JSON local do histórico; se ausente, lê do S3",
                "  --saida=ARQUIVO     caminho do PDF (padrão: relatorio-processos_INICIO_a_FIM.pdf)",
                "  --bucket=NOME       bucket da camada Ouro (padrão: MONITORE_BUCKET ou S3_BUCKET)",
                "  --prefixo=PASTA     prefixo da camada Ouro (padrão: S3_PREFIXO_OURO ou ouro/)",
                "  --ajuda             mostra esta mensagem");
    }

    private static String valor(String[] args, int indice, String valorEmLinha, String chave) {
        if (valorEmLinha != null) {
            if (valorEmLinha.isBlank()) {
                throw new IllegalArgumentException("Valor vazio para " + chave + ".");
            }
            return valorEmLinha;
        }
        if (indice + 1 >= args.length || args[indice + 1].startsWith("--")) {
            throw new IllegalArgumentException("Falta o valor para " + chave + ".");
        }
        return args[indice + 1];
    }

    private static LocalDate parseData(String texto, String nome) {
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(nome + " inválido: use AAAA-MM-DD (ex.: 2026-11-01).");
        }
    }

    private static String primeiroEnv(String... nomes) {
        for (String nome : nomes) {
            String valor = System.getenv(nome);
            if (valor != null && !valor.isBlank()) {
                return valor.trim();
            }
        }
        return "";
    }
}
