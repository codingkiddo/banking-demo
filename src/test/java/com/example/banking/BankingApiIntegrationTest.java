package com.example.banking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BankingApiIntegrationTest {

	@Autowired
	MockMvc mvc;

	@Test
	void createAccount_validationError_returnsProblemDetail() throws Exception {
		mvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
				.content("{\"ownerName\":\"Alice\",\"currency\":\"IN\"}")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validation failed"))
				.andExpect(jsonPath("$.code").value("validation_failed")).andExpect(jsonPath("$.errors", not(empty())))
				.andExpect(jsonPath("$.errors[0].field", anyOf(is("currency"), is("ownerName"))))
				.andExpect(jsonPath("$.traceId", notNullValue()));
	}

	@Test
	void deposit_then_withdraw_insufficientFunds_returnsBusinessProblemDetail() throws Exception {
		String a = createAccount("Alice", "INR");

		// withdrawing without deposit -> insufficient funds
		mvc.perform(post("/api/accounts/{id}/withdraw", a).contentType(MediaType.APPLICATION_JSON)
				.content("{\"amount\":10.00}")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("account.insufficient_funds"))
				.andExpect(jsonPath("$.args", not(empty()))).andExpect(jsonPath("$.traceId", notNullValue()));
	}

	@Test
	void transfer_isIdempotent_sameKeySameBody_returnsSameTransfer() throws Exception {
		String a = createAccount("Alice", "INR");
		String b = createAccount("Bob", "INR");

		// seed funds
		mvc.perform(post("/api/accounts/{id}/deposit", a).contentType(MediaType.APPLICATION_JSON)
				.content("{\"amount\":1000.00}")).andExpect(status().isOk());

		String key = UUID.randomUUID().toString();
		String body = String.format("{\"fromAccountId\":\"%s\",\"toAccountId\":\"%s\",\"amount\":250.00}", a, b);

		String t1 = createTransfer(key, body).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id", not(isEmptyString()))).andReturn().getResponse().getContentAsString();

		String transferId1 = readJsonField(t1, "$.id");

		String t2 = createTransfer(key, body).andExpect(status().isCreated()).andReturn().getResponse()
				.getContentAsString();

		String transferId2 = readJsonField(t2, "$.id");

		// Same idempotency key + same request => same transfer id
		org.junit.jupiter.api.Assertions.assertEquals(transferId1, transferId2);
	}

	@Test
	void transfer_reusingIdempotencyKeyWithDifferentBody_returns409() throws Exception {
		String a = createAccount("Alice", "INR");
		String b = createAccount("Bob", "INR");

		mvc.perform(post("/api/accounts/{id}/deposit", a).contentType(MediaType.APPLICATION_JSON)
				.content("{\"amount\":1000.00}")).andExpect(status().isOk());

		String key = UUID.randomUUID().toString();
		String body1 = String.format("{\"fromAccountId\":\"%s\",\"toAccountId\":\"%s\",\"amount\":100.00}", a, b);
		String body2 = String.format("{\"fromAccountId\":\"%s\",\"toAccountId\":\"%s\",\"amount\":101.00}", a, b);

		createTransfer(key, body1).andExpect(status().isCreated());

		mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
				.content(body2)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("transfer.idempotency_conflict"))
				.andExpect(jsonPath("$.traceId", notNullValue()));
	}

	@Test
	void transfer_currencyMismatch_returns400() throws Exception {
		String inr = createAccount("Alice", "INR");
		String usd = createAccount("Bob", "USD");

		mvc.perform(post("/api/accounts/{id}/deposit", inr).contentType(MediaType.APPLICATION_JSON)
				.content("{\"amount\":1000.00}")).andExpect(status().isOk());

		String key = UUID.randomUUID().toString();
		String body = String.format("{\"fromAccountId\":\"%s\",\"toAccountId\":\"%s\",\"amount\":10.00}", inr, usd);

		mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
				.content(body)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("account.currency_mismatch"))
				.andExpect(jsonPath("$.args", hasSize(greaterThanOrEqualTo(4))))
				.andExpect(jsonPath("$.traceId", notNullValue()));
	}

	@Test
	void transfer_sameAccount_returns400() throws Exception {
		String a = createAccount("Alice", "INR");

		String key = UUID.randomUUID().toString();
		String body = String.format("{\"fromAccountId\":\"%s\",\"toAccountId\":\"%s\",\"amount\":10.00}", a, a);

		mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
				.content(body)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("transfer.same_account"))
				.andExpect(jsonPath("$.traceId", notNullValue()));
	}

	private String createAccount(String owner, String currency) throws Exception {
		MvcResult res = mvc
				.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"ownerName\":\"%s\",\"currency\":\"%s\"}", owner, currency)))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id", not(isEmptyString()))).andReturn();

		return readJsonField(res.getResponse().getContentAsString(), "$.id");
	}

	private org.springframework.test.web.servlet.ResultActions createTransfer(String key, String body)
			throws Exception {
		return mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private static String readJsonField(String json, String path) {
		// spring-test brings JsonPath
		return com.jayway.jsonpath.JsonPath.read(json, path);
	}
}
