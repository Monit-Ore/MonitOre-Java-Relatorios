package monitore;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public class Main {
    public static void main(String[] args) {
        DefaultCredentialsProvider credentialsProvider = DefaultCredentialsProvider.create();

        S3Provider s3Provider = new S3Provider(credentialsProvider);

        try (S3Client s3 = s3Provider.getS3Client()) {

            s3.listBuckets().buckets().forEach(bucket ->
                    System.out.println("Bucket encontrado: " + bucket.name())
            );

        } catch (Exception e) {
            System.err.println("Erro ao conectar no S3: " + e.getMessage());
        }
    }
}
