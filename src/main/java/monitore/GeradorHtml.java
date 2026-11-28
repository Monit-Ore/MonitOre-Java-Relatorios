package monitore;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Preenche o template relatorio-processos.html e devolve o HTML como String.
 */
public class GeradorHtml {
    private static final String NOME_TEMPLATE = "relatorio-processos";
    private static final String SEM_DADO_PERIODO = "—";

    private final TemplateEngine templateEngine;

    public GeradorHtml() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new TemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }

    public String gerarHtml(List<RelatorioTorre> torres, String atualizadoEm, int totalLeituras) {
        return gerarHtml(torres, atualizadoEm, totalLeituras, null, null);
    }

    public String gerarHtml(List<RelatorioTorre> torres, String atualizadoEm, int totalLeituras,
                            LocalDate inicio, LocalDate fim) {
        Set<String> nomesTorre = new HashSet<>();
        Set<String> pcs = new HashSet<>();
        for (RelatorioTorre torre : torres) {
            nomesTorre.add(torre.getTorre());
            pcs.add(torre.getTorre() + "|" + torre.getPcIndustrial());
        }

        Context contexto = new Context();
        contexto.setVariable("torres", torres);
        contexto.setVariable("dataGeracao",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        contexto.setVariable("atualizadoEm", atualizadoEm);
        contexto.setVariable("totalTorres", nomesTorre.size());
        contexto.setVariable("totalPcs", pcs.size());
        contexto.setVariable("totalLeituras", totalLeituras);
        contexto.setVariable("periodo", inicio != null && fim != null
                ? inicio.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " a " + fim.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                :SEM_DADO_PERIODO);

        return templateEngine.process(NOME_TEMPLATE, contexto);
    }
}
