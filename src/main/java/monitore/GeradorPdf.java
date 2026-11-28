package monitore;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Converte o HTML gerado pelo GeradorHtml em um arquivo PDF.
 */
public class GeradorPdf {
    public void gerarPdf(String html, String nomeArquivo) {
        System.out.println("Gerando PDF: " + nomeArquivo);

        try (OutputStream arquivo = new FileOutputStream(nomeArquivo)) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(arquivo);
            builder.run();

            System.out.println("PDF gerado com sucesso!");
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao gerar o PDF: " + e.getMessage(), e);
        }
    }
}
