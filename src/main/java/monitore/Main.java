package monitore;

import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.File;
import java.util.List;

public class Main {
    private static final String NOME_PDF = "relatorio-processos.pdf";
    private static final int LIMITE_PROCESSOS_POR_METRICA = 5;

    public static void main(String[] args) {
        try (LeituraGold leitura = new LeituraGold()) {
            // 1) Lista o que existe no prefixo gold/ e le o historico de processos
            List<String> chaves = leitura.listarObjetos();
            System.out.println("Objetos encontrados em gold/: " + chaves.size());
            for (String chave : chaves) {
                System.out.println("- " + chave);
            }

            HistoricoGold historico = new HistoricoGold(leitura);
            historico.carregar();
            List<RelatorioTorre> torres = historico.montarRelatorio(LIMITE_PROCESSOS_POR_METRICA);

            // 2) O template preenchido vira HTML
            String html = new GeradorHtml().gerarHtml(
                    torres,
                    historico.getAtualizadoEm(),
                    historico.getProcessos().size());

            // 3) O HTML vira PDF
            new GeradorPdf().gerarPdf(html, NOME_PDF);
            System.out.println("PDF salvo em: " + new File(NOME_PDF).getAbsolutePath());
        } catch (S3Exception e) {
            System.err.println("Erro ao acessar o S3: " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("Erro ao gerar o relatório: " + e.getMessage());
        }
    }
}
