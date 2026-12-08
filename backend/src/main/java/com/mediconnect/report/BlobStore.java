package com.mediconnect.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** Where the encrypted report files go (app.reports.store). */
interface BlobStore {

	void put(String name, byte[] data);

	byte[] get(String name);

	/** A folder on this server's disk: fine for one server, lost if the disk is. */
	@Component
	@ConditionalOnProperty(name = "app.reports.store", havingValue = "local", matchIfMissing = true)
	class Local implements BlobStore {

		private final Path dir;

		Local(@Value("${app.reports.storage-dir}") Path dir) {
			this.dir = dir;
		}

		@Override
		public void put(String name, byte[] data) {
			try {
				Files.createDirectories(dir);
				Files.write(dir.resolve(name), data);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		@Override
		public byte[] get(String name) {
			try {
				return Files.readAllBytes(dir.resolve(name));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}

	}

	/** Persistent storage for small deployments that have PostgreSQL and no report volume. */
	@Component
	@ConditionalOnProperty(name = "app.reports.store", havingValue = "postgres")
	class Postgres implements BlobStore {

		private final JdbcTemplate jdbc;

		Postgres(JdbcTemplate jdbc) {
			this.jdbc = jdbc;
		}

		@Override
		public void put(String name, byte[] data) {
			jdbc.update("insert into encrypted_report_blob (storage_key, ciphertext) values (?, ?)", name, data);
		}

		@Override
		public byte[] get(String name) {
			return jdbc.queryForObject("select ciphertext from encrypted_report_blob where storage_key = ?", byte[].class, name);
		}
	}

	/** An S3 bucket, or any S3-compatible store (MinIO, Cloudflare R2) when an endpoint is set; shared by every server. */
	@Component
	@ConditionalOnProperty(name = "app.reports.store", havingValue = "s3")
	class S3 implements BlobStore {

		private final S3Client s3;
		private final String bucket;

		S3(@Value("${app.reports.s3.bucket}") String bucket, @Value("${app.reports.s3.endpoint}") String endpoint,
				@Value("${app.reports.s3.region}") String region, @Value("${app.reports.s3.access-key}") String accessKey,
				@Value("${app.reports.s3.secret-key}") String secretKey) {
			var builder = S3Client.builder().region(Region.of(region))
				// without keys the SDK's usual chain applies (environment, instance role)
				.credentialsProvider(accessKey.isBlank() ? DefaultCredentialsProvider.builder().build()
					: StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
			// MinIO and most S3-compatible stores need path-style URLs (endpoint/bucket/key)
			if (!endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint)).forcePathStyle(true);
			this.s3 = builder.build();
			this.bucket = bucket;
		}

		@Override
		public void put(String name, byte[] data) {
			s3.putObject(b -> b.bucket(bucket).key("reports/" + name).contentType("application/octet-stream"), RequestBody.fromBytes(data));
		}
		@Override
		public byte[] get(String name) {
			return s3.getObjectAsBytes(b -> b.bucket(bucket).key("reports/" + name)).asByteArray();
		}

	}
}
