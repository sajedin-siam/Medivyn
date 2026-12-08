package com.mediconnect.report;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Report files, encrypted with AES-256-GCM before they reach the store (local disk or S3), so the store only ever holds ciphertext. */
@Component
class ReportStorage {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final BlobStore store;
	private final SecretKeySpec key;

	ReportStorage(BlobStore store, @Value("${app.reports.encryption-key}") String base64Key) {
		this.store = store;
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
			store.put(name, ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array());
			return name;
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	byte[] read(String name) {
		byte[] sealed = store.get(name);
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, sealed, 0, 12));
			return cipher.doFinal(sealed, 12, sealed.length - 12);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Unable to decrypt report", e);
		}
	}
}
