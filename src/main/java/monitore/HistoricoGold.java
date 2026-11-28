package monitore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Busca e interpreta o historico de processos da camada Gold.
 * Aceita os formatos de JSON usados pelo pipeline (snake_case, UPPER_CASE e camelCase).
 */
public class HistoricoGold {
    private static final String NOME_ARQUIVO = "historico_processos.json";
    private static final String SEM_DADO = "—";
    private static final Pattern DATA_BRASILEIRA = Pattern.compile("^(\\d{2})/(\\d{2})/(\\d{4})");

    private final LeituraGold leitura;
    private final String jsonLocal;
    private final List<Processo> processos = new ArrayList<>();
    private String atualizadoEm = SEM_DADO;

    /** Le o historico diretamente do bucket do Gold. */
    public HistoricoGold(LeituraGold leitura) {
        this.leitura = leitura;
        this.jsonLocal = null;
    }

    /** Via alternativa para testar com um JSON local, sem precisar do S3. */
    public HistoricoGold(String json) {
        this.leitura = null;
        this.jsonLocal = json;
    }

    /** Carrega o JSON e converte cada registro em um Processo. */
    public void carregar() {
        String json = jsonLocal != null ? jsonLocal : leitura.lerJson(NOME_ARQUIVO);
        processos.clear();

        try {
            JsonNode raiz = new ObjectMapper().readTree(json);
            if (raiz == null) {
                return;
            }

            // O pipeline atual grava { "atualizado_em": ..., "registros": [...] },
            // mas tambem existem versoes do Gold com um array direto na raiz.
            JsonNode registros = raiz.isArray() ? raiz : raiz.path("registros");
            for (JsonNode registro : registros) {
                processos.add(paraProcesso(registro));
            }

            JsonNode atualizado = primeiroNo(raiz, "atualizado_em", "atualizadoEm");
            if (atualizado != null && !atualizado.isNull()) {
                atualizadoEm = atualizado.asText();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível ler o histórico Gold: " + e.getMessage(), e);
        }
    }

    /**
     * Mantém apenas as leituras cuja data está entre início e fim (inclusive).
     * Deve ser chamado depois de carregar(). O total usado no PDF passa a ser
     * o do período escolhido na tela, não o histórico inteiro.
     */
    public int filtrarPorPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new IllegalArgumentException("Período inválido: informe início e fim.");
        }
        if (inicio.isAfter(fim)) {
            throw new IllegalArgumentException("Período inválido: o início não pode ser maior que o fim.");
        }

        processos.removeIf(processo -> {
            LocalDate data = paraData(processo.getDataHora());
            return data == null || data.isBefore(inicio) || data.isAfter(fim);
        });
        return processos.size();
    }

    /** Converte os formatos de data usados pelo pipeline para LocalDate. */
    private LocalDate paraData(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String texto = valor.trim();

        // ISO: 2026-11-25, 2026-11-25T19:29:40, 2026-11-25T19:29:40-03:00...
        if (texto.length() >= 10) {
            try {
                return LocalDate.parse(texto.substring(0, 10));
            } catch (Exception ignorado) {
                // tenta o formato brasileiro abaixo
            }
        }

        // Formato legado: 25/11/2026 ou 25/11/2026 19:29:40
        Matcher matcher = DATA_BRASILEIRA.matcher(texto);
        if (matcher.find()) {
            try {
                return LocalDate.of(
                        Integer.parseInt(matcher.group(3)),
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(1)));
            } catch (Exception ignorado) {
                return null;
            }
        }
        return null;
    }

    /**
     * Monta os blocos do relatorio: um por torre / PC industrial, com os
     * processos que mais consomem CPU, RAM e disco em cada um.
     */
    public List<RelatorioTorre> montarRelatorio(int limite) {
        Map<String, List<Processo>> grupos = new LinkedHashMap<>();
        for (Processo processo : processos) {
            // O System Idle Process (PID 0) do Windows nao consome CPU: o % dele
            // representa o tempo ocioso. Sem esse filtro ele apareceria no topo
            // do ranking e distorceria o relatorio.
            if (ehProcessoOcioso(processo)) {
                continue;
            }
            String chave = processo.getTorre() + "|" + processo.getPcIndustrial();
            grupos.computeIfAbsent(chave, ignored -> new ArrayList<>()).add(processo);
        }

        List<RelatorioTorre> relatorio = new ArrayList<>();
        for (List<Processo> leituras : grupos.values()) {
            List<Processo> ultimos = ultimaLeituraPorProcesso(leituras);
            if (ultimos.isEmpty()) {
                continue;
            }

            Processo referencia = ultimos.get(0);
            RelatorioTorre bloco = new RelatorioTorre();
            bloco.setTorre(referencia.getTorre());
            bloco.setPcIndustrial(referencia.getPcIndustrial());
            bloco.setMineradora(referencia.getMineradora());
            bloco.setTopCpu(top(
                    ultimos,
                    Comparator.comparingDouble(Processo::getCpuPct)
                            .thenComparingDouble(Processo::getRamPct)
                            .thenComparing(Processo::getProcesso),
                    limite));
            bloco.setTopRam(top(
                    ultimos,
                    Comparator.comparingDouble(Processo::getRamPct)
                            .thenComparingDouble(Processo::getRamMb)
                            .thenComparing(Processo::getProcesso),
                    limite));

            // Nem toda versao do Gold tem disco por processo; quando nao tem,
            // a tabela do PDF avisa que o dado nao esta disponivel.
            List<Processo> comDisco = new ArrayList<>();
            for (Processo processo : ultimos) {
                if (processo.getDiscoMb() != null) {
                    comDisco.add(processo);
                }
            }
            bloco.setTopDisco(top(
                    comDisco,
                    Comparator.comparingDouble(Processo::getDiscoMb).thenComparing(Processo::getProcesso),
                    limite));

            relatorio.add(bloco);
        }

        relatorio.sort(Comparator.comparing(RelatorioTorre::getTorre)
                .thenComparing(RelatorioTorre::getPcIndustrial));
        return relatorio;
    }

    public List<Processo> getProcessos() {
        return processos;
    }

    public String getAtualizadoEm() {
        return atualizadoEm;
    }

    private Processo paraProcesso(JsonNode node) {
        Processo processo = new Processo();
        processo.setTorre(texto(node, "torre", "NOME_TORRE", "nomeTorre", "CODIGO_TORRE", "codigoTorre"));
        processo.setPcIndustrial(texto(node, "pc", "pc_industrial", "PC_INDUSTRIAL", "pcIndustrial", "hostname"));
        processo.setMineradora(texto(node, "mineradora", "MINERADORA"));
        processo.setProcesso(texto(node, "processo", "PROCESSO"));
        processo.setPid(texto(node, "pid", "PID"));
        processo.setDataHora(texto(node, "data_hora", "DATA_HORA", "dataHora", "data"));
        processo.setCpuPct(numero(node, "cpu_pct", "cpu_global_pct", "PROC_CPU_GLOBAL_PCT", "procCpuGlobalPct"));
        processo.setCpuAbsolutaPct(numero(node, "cpu_absoluta_pct", "PROC_CPU_ABSOLUTA_PCT", "procCpuAbsolutaPct"));
        processo.setRamPct(numero(node, "ram_pct", "PROC_RAM_PCT", "procRamPct"));
        processo.setRamMb(numero(node, "ram_mb", "PROC_RAM_MB", "procRamMb"));
        processo.setDiscoMb(numero(node, "disco_mb", "disco_io_mbs", "PROC_DISCO_IO_MBS", "procDiscoIoMbs",
                "discoMbs"));
        processo.setNivel(texto(node, "nivel", "NIVEL", "NIVEL_PROCESSO"));
        return processo;
    }

    private boolean ehProcessoOcioso(Processo processo) {
        String nome = processo.getProcesso().trim().toLowerCase(Locale.ROOT);
        String pid = processo.getPid().trim();
        return pid.equals("0")
                || nome.equals("idle")
                || nome.startsWith("system idle");
    }

    private List<Processo> ultimaLeituraPorProcesso(List<Processo> leituras) {
        Map<String, Processo> porProcesso = new LinkedHashMap<>();
        for (Processo processo : leituras) {
            String chave = processo.getProcesso() + "|" + processo.getPid();
            Processo atual = porProcesso.get(chave);
            if (atual == null || processo.getDataHora().compareTo(atual.getDataHora()) > 0) {
                porProcesso.put(chave, processo);
            }
        }
        return new ArrayList<>(porProcesso.values());
    }

    private List<Processo> top(List<Processo> processos, Comparator<Processo> comparador, int limite) {
        List<Processo> ordenados = new ArrayList<>(processos);
        ordenados.sort(comparador.reversed());
        return new ArrayList<>(ordenados.subList(0, Math.min(limite, ordenados.size())));
    }

    private JsonNode primeiroNo(JsonNode node, String... chaves) {
        for (String chave : chaves) {
            JsonNode valor = node.get(chave);
            if (valor != null) {
                return valor;
            }
        }
        return null;
    }

    private String texto(JsonNode node, String... chaves) {
        JsonNode valor = primeiroNo(node, chaves);
        if (valor == null || valor.isNull() || valor.asText().isBlank()) {
            return SEM_DADO;
        }
        return valor.asText();
    }

    private Double numero(JsonNode node, String... chaves) {
        for (String chave : chaves) {
            JsonNode valor = node.get(chave);
            if (valor == null || valor.isNull()) {
                continue;
            }
            if (valor.isNumber()) {
                return valor.asDouble();
            }
            try {
                return Double.valueOf(valor.asText().replace(",", "."));
            } catch (NumberFormatException ignorado) {
                // tenta o próximo nome de campo
            }
        }
        return null;
    }
}
