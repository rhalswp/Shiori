package com.shiori.global.storage.s3;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.S3Client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class S3ConfigTest {

    @Test
    void createsS3ClientWithConfiguredRegion() {
        S3Properties properties = new S3Properties(
                "ap-northeast-2",
                "test-bucket"
        );

        S3Config config = new S3Config();

        try (S3Client client = config.s3Client(properties)) {
            assertNotNull(client);
            assertEquals(
                    "ap-northeast-2",
                    client.serviceClientConfiguration()
                            .region()
                            .id()
            );
        }
    }
}