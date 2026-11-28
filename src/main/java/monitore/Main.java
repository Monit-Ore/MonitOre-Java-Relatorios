package monitore;

import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Main {
    private static final int LIMITE_PROCESSOS_POR_METRICA = 5;

    public static void main(String[] args) {
        ArgumentosRelatorio configuracao;
        try {
            configuracao = ArgumentosRelatorio.parse(args);
        } catch (IllegalArgumentException erro) {
            System.err.println("Erro nos argumentos: " + erro.getMessage());
            System.err.println(ArgumentosRelatorio.uso());
            System.exit(2);
            return;
        }

        if (configuracao.isAjuda()) {
            System.out.println(ArgumentosRelatorio.uso());
            return;
        }

        try {
            String json = configuracao.getEntrada() != null
                    ? Files.readString(configuracao.getEntrada(), StandardCharsets.UTF_8)
                    : lerHistoricoDoS3(configuracao);

            HistoricoGold historico = new HistoricoGold(json);
            historico.carregar();
            int leiturasNoPeriodo = historico.filtrarPorPeriodo(
                    configuracao.getInicio(), configuracao.getFim());
            List<RelatorioTorre> torres = historico.montarRelatorio(LIMITE_PROCESSOS_POR_METRICA);

            String html = new GeradorHtml().gerarHtml(
                    torres,
                    historico.getAtualizadoEm(),
                    leiturasNoPeriodo,
                    configuracao.getInicio(),
                    configuracao.getFim());

            Path saida = configuracao.getSaida().toAbsolutePath();
            Path diretorio = saida.getParent();
            if (diretorio != null) {
                Files.createDirectories(diretorio);
            }
            new GeradorPdf().gerarPdf(html, saida.toString());

            System.out.println("Período: " + configuracao.getInicio() + " a " + configuracao.getFim());
            System.out.println("Leituras no período: " + leiturasNoPeriodo);
            System.out.println("PDF salvo em: " + saida);
        } catch (S3Exception e) {
            System.err.println("Erro ao acessar o S3: " + e.getMessage());
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Erro de arquivo: " + e.getMessage());
            System.exit(1);
        } catch (RuntimeException e) {
            System.err.println("Erro ao gerar o relatório: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Modo autônomo: o jar busca o histórico diretamente na camada Gold do S3. */
    private static String lerHistoricoDoS3(ArgumentosRelatorio configuracao) {
        try (LeituraGold leitura = new LeituraGold(
                configuracao.getBucket(), configuracao.getPrefixo())) {
            return leitura.lerJson("historico_processos.json");
        }
    }
}
