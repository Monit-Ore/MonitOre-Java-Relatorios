package monitore;

/**
 * Uma leitura de processo do historico da camada Ouro.
 * Os nomes dos campos aceitam os formatos snake_case, UPPER_CASE e camelCase
 * usados pelos diferentes productores do MonitOre (ver HistoricoOuro).
 */
public class Processo {
    private String torre;
    private String pcIndustrial;
    private String mineradora;
    private String processo;
    private String pid;
    private String dataHora;
    private Double cpuPct;
    private Double cpuAbsolutaPct;
    private Double ramPct;
    private String nivel;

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

    public String getProcesso() {
        return processo;
    }

    public void setProcesso(String processo) {
        this.processo = processo;
    }

    public String getPid() {
        return pid;
    }

    public void setPid(String pid) {
        this.pid = pid;
    }

    public String getDataHora() {
        return dataHora;
    }

    public void setDataHora(String dataHora) {
        this.dataHora = dataHora;
    }

    /**
     * Valores ausentes viram 0 para nao quebrar o template e o ranking.
     */
    public double getCpuPct() {
        return cpuPct == null ? 0 : cpuPct;
    }

    public void setCpuPct(Double cpuPct) {
        this.cpuPct = cpuPct;
    }

    public double getCpuAbsolutaPct() {
        return cpuAbsolutaPct == null ? 0 : cpuAbsolutaPct;
    }

    public void setCpuAbsolutaPct(Double cpuAbsolutaPct) {
        this.cpuAbsolutaPct = cpuAbsolutaPct;
    }

    public double getRamPct() {
        return ramPct == null ? 0 : ramPct;
    }

    public void setRamPct(Double ramPct) {
        this.ramPct = ramPct;
    }

    public String getNivel() {
        return nivel;
    }

    public void setNivel(String nivel) {
        this.nivel = nivel;
    }
}
