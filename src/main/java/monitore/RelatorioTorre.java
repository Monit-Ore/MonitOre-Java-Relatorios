package monitore;

import java.util.ArrayList;
import java.util.List;

/**
 * Agrupa os processos de uma torre / PC industrial e os destaques por metrica.
 */
public class RelatorioTorre {
    private String torre;
    private String pcIndustrial;
    private String mineradora;
    private List<Processo> topCpu = new ArrayList<>();
    private List<Processo> topRam = new ArrayList<>();
    private List<Processo> topDisco = new ArrayList<>();

    public String getTorre() {
        return torre;
    }

    public void setTorre(String torre) {
        this.torre = torre;
    }

    public String getPcIndustrial() {
        return pcIndustrial;
    }

    public void setPcIndustrial(String pcIndustrial) {
        this.pcIndustrial = pcIndustrial;
    }

    public String getMineradora() {
        return mineradora;
    }

    public void setMineradora(String mineradora) {
        this.mineradora = mineradora;
    }

    public List<Processo> getTopCpu() {
        return topCpu;
    }

    public void setTopCpu(List<Processo> topCpu) {
        this.topCpu = topCpu;
    }

    public List<Processo> getTopRam() {
        return topRam;
    }

    public void setTopRam(List<Processo> topRam) {
        this.topRam = topRam;
    }

    public List<Processo> getTopDisco() {
        return topDisco;
    }

    public void setTopDisco(List<Processo> topDisco) {
        this.topDisco = topDisco;
    }
}
