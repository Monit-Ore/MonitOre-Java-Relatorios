package monitore;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.ArrayList;
import java.util.List;

/**
 * Responsável por ler do S3 os objetos da camada Ouro.
 */
public class LeituraOuro implements AutoCloseable {
    public static final String NOME_BUCKET = "s3-monitore-teste-14-10";
    public static final String PREFIXO_OURO = "ouro/";

    private final String nomeBucket;
    private final String prefixo;
    private final S3Client s3Client;

    public LeituraOuro() {
        this(NOME_BUCKET, PREFIXO_OURO);
    }

    public LeituraOuro(String nomeBucket, String prefixo) {
        this.nomeBucket = nomeBucket;
        this.prefixo = prefixo;
        this.s3Client = new S3Provider().getS3Client();
    }

    /**
     * Lista todas as chaves do bucket que começam com o prefixo Ouro.
     * Usa listObjectsV2 com paginação para buscar todos os objetos, não apenas a primeira página.
     *
     * @return lista de chaves (ex.: ouro/processos_atencao.json)
     */
    public List<String> listarObjetos() {
        List<String> chaves = new ArrayList<>();
        String continuationToken = null;

        do {
            ListObjectsV2Request requisicao = ListObjectsV2Request.builder()
                    .bucket(nomeBucket)
                    .prefix(prefixo)
                    .continuationToken(continuationToken)
                    .build();

            ListObjectsV2Response resposta = s3Client.listObjectsV2(requisicao);
            for (S3Object objeto : resposta.contents()) {
                chaves.add(objeto.key());
            }

            continuationToken = Boolean.TRUE.equals(resposta.isTruncated())
                    ? resposta.nextContinuationToken()
                    : null;
        } while (continuationToken != null);

        return chaves;
    }

    /**
     * Baixa o conteúdo de um JSON do Ouro pelo nome do arquivo (ex.: historico_processos.json).
     * O arquivo pode estar direto no prefixo ou em subpastas.
     */
    public String lerJson(String nomeArquivo) {
        String chave = listarObjetos().stream()
                .filter(item -> item.equals(nomeArquivo) || item.endsWith("/" + nomeArquivo))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Arquivo '" + nomeArquivo + "' não encontrado em " + prefixo));

        GetObjectRequest requisicao = GetObjectRequest.builder()
                .bucket(nomeBucket)
                .key(chave)
                .build();

        return s3Client.getObjectAsBytes(requisicao).asUtf8String();
    }

    @Override
    public void close() {
        s3Client.close();
    }
}
