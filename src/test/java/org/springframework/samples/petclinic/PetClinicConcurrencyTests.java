package org.springframework.samples.petclinic;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpClient;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class PetClinicConcurrencyTests {

	private static final int ROUNDS = 25;

	@LocalServerPort
	private int port;

	@Autowired
	private OwnerRepository ownerRepository;

	@Test
	public void testDuplicatePetNameRaceConditionIsBlocked() throws Exception {
		int ownerId = 1;
		Optional<Owner> initialOwnerOpt = ownerRepository.findById(ownerId);
		assertThat(initialOwnerOpt).isPresent();
		Owner owner = initialOwnerOpt.get();

		int initialPetCount = owner.getPets().size();
		String duplicatePetName = "ConcurrencyTestPet";

		// Ensure duplicate pet name does not exist yet
		assertThat(owner.getPet(duplicatePetName)).isNull();

		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();

		int threadCount = 2;
		ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
		CountDownLatch readyLatch = new CountDownLatch(threadCount);
		CountDownLatch startLatch = new CountDownLatch(1);
		CountDownLatch doneLatch = new CountDownLatch(threadCount);

		AtomicInteger successCount = new AtomicInteger(0);
		AtomicInteger failureCount = new AtomicInteger(0);

		for (int i = 0; i < threadCount; i++) {
			executorService.submit(() -> {
				readyLatch.countDown();
				try {
					startLatch.await(); // Wait to start simultaneously

					HttpHeaders headers = new HttpHeaders();
					headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

					MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
					map.add("name", duplicatePetName);
					map.add("birthDate", "2020-01-01");
					map.add("type", "cat");

					ResponseEntity<String> response = restClient.post()
						.uri("/owners/" + ownerId + "/pets/new")
						.contentType(MediaType.APPLICATION_FORM_URLENCODED)
						.body(map)
						.exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
							.headers(res.getHeaders())
							.body(res.bodyTo(String.class)));

					String body = response.getBody();
					// Successful form POST redirects to owner page (3xx) or returns owner
					// page (2xx).
					// Validation failures re-render the form with "is already in use".
					boolean validationFailure = body != null && body.contains("is already in use");
					if (!validationFailure && (response.getStatusCode().is2xxSuccessful()
							|| response.getStatusCode().is3xxRedirection())) {
						successCount.incrementAndGet();
					}
					else {
						failureCount.incrementAndGet();
					}
				}
				catch (Exception e) {
					failureCount.incrementAndGet();
				}
				finally {
					doneLatch.countDown();
				}
			});
		}

		try {
			boolean ready = readyLatch.await(10, TimeUnit.SECONDS);
			assertThat(ready).isTrue();
			startLatch.countDown();
			boolean completed = doneLatch.await(10, TimeUnit.SECONDS);
			assertThat(completed).isTrue();
		}
		finally {
			executorService.shutdown();
		}

		Owner updatedOwner = ownerRepository.findById(ownerId).get();
		int newPetCount = updatedOwner.getPets().size();

		System.out.println("--- Concurrency Test Assertions ---");
		System.out.println("Successful additions: " + successCount.get());
		System.out.println("Failed additions: " + failureCount.get());
		System.out.println("Original Pet Count: " + initialPetCount);
		System.out.println("Final Pet Count: " + newPetCount);

		// With the fix, exactly ONE concurrent request must succeed
		assertThat(successCount.get()).isEqualTo(1);
		assertThat(newPetCount).isEqualTo(initialPetCount + 1);

		long countWithDuplicateName = updatedOwner.getPets()
			.stream()
			.filter(p -> duplicatePetName.equalsIgnoreCase(p.getName()))
			.count();
		assertThat(countWithDuplicateName).isEqualTo(1);
	}

	@Test
	void concurrentVisitsForTheSamePetAreAllKept() throws Exception {
		int ownerId = 6;
		int petId = 7;
		int before = pet(ownerId, petId).getVisits().size();

		for (int round = 0; round < ROUNDS; round++) {
			submitTogether(visitForm(ownerId, petId, "first " + round), visitForm(ownerId, petId, "second " + round));
		}

		assertThat(pet(ownerId, petId).getVisits()).hasSize(before + 2 * ROUNDS);
	}

	@Test
	void concurrentlyAddedPetsAreAllKept() throws Exception {
		int ownerId = 10;
		int before = ownerRepository.findById(ownerId).orElseThrow().getPets().size();

		for (int round = 0; round < ROUNDS; round++) {
			submitTogether(petForm(ownerId, "First " + round), petForm(ownerId, "Second " + round));
		}

		assertThat(ownerRepository.findById(ownerId).orElseThrow().getPets()).hasSize(before + 2 * ROUNDS);
	}

	@Test
	void anOwnerUpdateIsNotRevertedByAVisitBookedAtTheSameTime() throws Exception {
		int ownerId = 3;
		int petId = 3;

		for (int round = 0; round < ROUNDS; round++) {
			String telephone = String.format("555%07d", round);
			submitTogether(
					new Form("/owners/" + ownerId + "/edit",
							Map.of("firstName", "Eduardo", "lastName", "Rodriquez", "address", "2693 Commerce St.",
									"city", "McFarland", "telephone", telephone)),
					visitForm(ownerId, petId, "visit " + round));
			assertThat(ownerRepository.findById(ownerId).orElseThrow().getTelephone()).isEqualTo(telephone);
		}
	}

	private Pet pet(int ownerId, int petId) {
		return ownerRepository.findById(ownerId).orElseThrow().getPet(petId);
	}

	private static Form petForm(int ownerId, String name) {
		return new Form("/owners/" + ownerId + "/pets/new",
				Map.of("name", name, "birthDate", "2020-01-01", "type", "cat"));
	}

	private static Form visitForm(int ownerId, int petId, String description) {
		return new Form("/owners/" + ownerId + "/pets/" + petId + "/visits/new",
				Map.of("date", LocalDate.now().plusDays(7).toString(), "description", description));
	}

	/**
	 * Submits two forms at the same moment, and checks that both users are told that it
	 * worked.
	 */
	private void submitTogether(Form first, Form second) throws Exception {
		CyclicBarrier start = new CyclicBarrier(2);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			List<Future<HttpStatusCode>> responses = Stream.of(first, second).map(form -> executor.submit(() -> {
				start.await(10, TimeUnit.SECONDS);
				return submit(form);
			})).toList();
			for (Future<HttpStatusCode> response : responses) {
				assertThat(response.get(30, TimeUnit.SECONDS)).isEqualTo(HttpStatus.FOUND);
			}
		}
		finally {
			executor.shutdownNow();
		}
	}

	private HttpStatusCode submit(Form form) {
		MultiValueMap<String, String> fields = new LinkedMultiValueMap<>();
		form.fields().forEach(fields::add);
		// Without following redirects: the redirect is what says that it worked
		HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
		return RestClient.builder()
			.requestFactory(new JdkClientHttpRequestFactory(client))
			.baseUrl("http://localhost:" + port)
			.build()
			.post()
			.uri(form.path())
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(fields)
			.exchange((request, response) -> response.getStatusCode());
	}

	private record Form(String path, Map<String, String> fields) {
	}

}
