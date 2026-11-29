package com.mediconnect.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Report files, encrypted with AES-256-GCM before they touch the disk.
 * shortcut: a local folder; move to the S3-compatible object store when the app runs on more than one server.
 */
@Component
class ReportStorage {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final Path dir;
	private final SecretKeySpec key;

	ReportStorage(@Value("${app.reports.storage-dir}") Path dir, @Value("${app.reports.encryption-key}") String base64Key) {
		this.dir = dir;
		byte[] raw = Base64.getDecoder().decode(base64Key);
		if (raw.length != 32) throw new IllegalStateException("app.reports.encryption-key must be 32 bytes, base64 encoded");
		this.key = new SecretKeySpec(raw, "AES");
	}

	/** Stores the bytes and returns the key to find them again. */
	String save(byte[] content) {
		try {
			byte[] iv = new byte[12];
			RANDOM.nextBytes(iv);
			Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
			c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
			byte[] sealed = c.doFinal(content);
			String name = UUID.randomUUID().toString();
			Files.createDirectories(dir);
			Files.write(dir.resolve(name), ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array());
			return name;
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
