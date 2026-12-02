package com.mediconnect.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mediconnect.account.Patient;
import com.mediconnect.account.UserRepository;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class ChannelsTest {

	@Test
	void emailGoesToTheAccountAddressAndAFailureIsNotThrown() {
		var mail = mock(JavaMailSender.class);
		var users = mock(UserRepository.class);
		when(users.findById("p1")).thenReturn(Optional.of(new Patient("p1", "Ayesha", "ayesha@x.test")));
		var channel = new EmailChannel(mail, users, "MediConnect <no-reply@x.test>");

		channel.send("p1", "New bill: ECG test (৳600).");
		var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mail).send(sent.capture());
		assertEquals("ayesha@x.test", sent.getValue().getTo()[0]);
		assertTrue(sent.getValue().getText().startsWith("New bill: ECG test"));

		doThrow(new MailSendException("down")).when(mail).send(any(SimpleMailMessage.class));
		channel.send("p1", "again");
	}

	@Test
	void smsGoesOnlyToUsersWithAPhoneNumber() throws Exception {
		var body = new AtomicReference<String>();
		var auth = new AtomicReference<String>();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", ex -> {
			auth.set(ex.getRequestHeaders().getFirst("Authorization"));
			body.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			ex.sendResponseHeaders(200, -1);
			ex.close();
		});
		server.start();
		try {
			var users = mock(UserRepository.class);
			var withPhone = new Patient("p1", "Ayesha", "a@x.test");
			withPhone.setPhone("+8801712345678");
			when(users.findById("p1")).thenReturn(Optional.of(withPhone));
			when(users.findById("p2")).thenReturn(Optional.of(new Patient("p2", "Kamal", "k@x.test")));
			var channel = new SmsChannel(users, "http://127.0.0.1:" + server.getAddress().getPort() + "/send", "key-1", "MediConnect");

			channel.send("p2", "no phone");
			assertNull(body.get());
			channel.send("p1", "Urgent: O+ blood needed");
			assertEquals("Bearer key-1", auth.get());
			assertTrue(body.get().contains("\"to\":\"+8801712345678\"") && body.get().contains("Urgent: O+ blood needed"));
		} finally {
			server.stop(0);
		}
	}
}
