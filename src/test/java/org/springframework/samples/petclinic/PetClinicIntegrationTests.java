/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.samples.petclinic;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "logging.level.sql=DEBUG")
public class PetClinicIntegrationTests {

	@LocalServerPort
	int port;

	@Autowired
	private VetRepository vets;

	@Test
	void findAll() {
		vets.findAll();
		vets.findAll(); // served from cache
	}

	@Test
	void ownerDetails() {
		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
		ResponseEntity<String> result = restClient.get().uri("/owners/1").retrieve().toEntity(String.class);
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
	}

	@Test
	void ownerList() {
		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
		ResponseEntity<String> result = restClient.get().uri("/owners?lastName=").retrieve().toEntity(String.class);
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
	}

	@Test
	void missingPetRendersNotFoundPage() {
		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
		restClient.get()
			.uri("/owners/1/pets/99999/edit?lang=en")
			.accept(MediaType.TEXT_HTML)
			.exchange((request, response) -> {
				assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
				assertThat(response.bodyTo(String.class)).contains("The requested page was not found.");
				return null;
			});
	}

	@Test
	void petFormLocalization() {
		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
		ResponseEntity<String> result = restClient.get()
			.uri("/owners/1/pets/new?lang=es")
			.retrieve()
			.toEntity(String.class);
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(result.getBody()).contains("Nombre", "Fecha de nacimiento", "Tipo", "Agregar nueva mascota");
	}

	@Test
	void visitFormLocalization() {
		RestClient restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
		ResponseEntity<String> result = restClient.get()
			.uri("/owners/1/pets/1/visits/new?lang=es")
			.retrieve()
			.toEntity(String.class);
		assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(result.getBody()).contains("Fecha", "Descripción");
	}

	public static void main(String[] args) {
		SpringApplication.run(PetClinicApplication.class, "--spring.docker.compose.lifecycle-management=NONE");
	}

}
