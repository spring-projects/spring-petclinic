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

package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for the {@code /api/owners} REST JSON endpoint in {@link OwnerController}.
 */
@WebMvcTest(OwnerController.class)
@DisabledInNativeImage
@DisabledInAotMode
class OwnerRestApiTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OwnerRepository owners;

	private Owner createOwnerWithPets() {
		Owner george = new Owner();
		george.setId(1);
		george.setFirstName("George");
		george.setLastName("Franklin");
		george.setAddress("110 W. Liberty St.");
		george.setCity("Madison");
		george.setTelephone("6085551023");

		PetType dog = new PetType();
		dog.setId(2);
		dog.setName("dog");

		Pet max = new Pet();
		max.setId(1);
		max.setName("Max");
		max.setBirthDate(LocalDate.of(2020, 9, 7));
		max.setType(dog);

		Visit visit = new Visit();
		visit.setId(10);
		visit.setDate(LocalDate.of(2024, 1, 15));
		visit.setDescription("Annual checkup");
		max.addVisit(visit);

		george.addPet(max);
		return george;
	}

	private Owner createOwnerWithoutPets() {
		Owner betty = new Owner();
		betty.setId(2);
		betty.setFirstName("Betty");
		betty.setLastName("Davis");
		betty.setAddress("638 Cardinal Ave.");
		betty.setCity("Sun Prairie");
		betty.setTelephone("6085551749");
		return betty;
	}

	@Test
	void listOwnersJsonReturnsAllOwnersWithPetsCleanly() throws Exception {
		given(this.owners.findAll()).willReturn(List.of(createOwnerWithPets(), createOwnerWithoutPets()));

		mockMvc.perform(get("/api/owners").accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$", hasSize(2)))
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[0].firstName").value("George"))
			.andExpect(jsonPath("$[0].lastName").value("Franklin"))
			.andExpect(jsonPath("$[0].address").value("110 W. Liberty St."))
			.andExpect(jsonPath("$[0].city").value("Madison"))
			.andExpect(jsonPath("$[0].telephone").value("6085551023"))
			.andExpect(jsonPath("$[0].new").doesNotExist())
			.andExpect(jsonPath("$[0].pets", hasSize(1)))
			.andExpect(jsonPath("$[0].pets[0].id").value(1))
			.andExpect(jsonPath("$[0].pets[0].name").value("Max"))
			.andExpect(jsonPath("$[0].pets[0].birthDate").value("2020-09-07"))
			.andExpect(jsonPath("$[0].pets[0].type").value("dog"))
			.andExpect(jsonPath("$[0].pets[0].owner").doesNotExist())
			.andExpect(jsonPath("$[0].pets[0].new").doesNotExist())
			.andExpect(jsonPath("$[0].pets[0].visits", hasSize(1)))
			.andExpect(jsonPath("$[0].pets[0].visits[0].id").value(10))
			.andExpect(jsonPath("$[0].pets[0].visits[0].date").value("2024-01-15"))
			.andExpect(jsonPath("$[0].pets[0].visits[0].description").value("Annual checkup"))
			.andExpect(jsonPath("$[1].id").value(2))
			.andExpect(jsonPath("$[1].firstName").value("Betty"))
			.andExpect(jsonPath("$[1].lastName").value("Davis"))
			.andExpect(jsonPath("$[1].pets", hasSize(0)));
	}

	@Test
	void listOwnersJsonReturnsEmptyArrayWhenNoOwnersExist() throws Exception {
		given(this.owners.findAll()).willReturn(List.of());

		mockMvc.perform(get("/api/owners").accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void listOwnersJsonHandlesPetWithNullTypeAndNoVisits() throws Exception {
		Owner owner = createOwnerWithoutPets();
		Pet mystery = new Pet();
		mystery.setId(5);
		mystery.setName("Mystery");
		mystery.setBirthDate(LocalDate.of(2021, 5, 1));
		owner.addPet(mystery);

		given(this.owners.findAll()).willReturn(List.of(owner));

		mockMvc.perform(get("/api/owners").accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].pets", hasSize(1)))
			.andExpect(jsonPath("$[0].pets[0].name").value("Mystery"))
			.andExpect(jsonPath("$[0].pets[0].type").value(nullValue()))
			.andExpect(jsonPath("$[0].pets[0].visits", hasSize(0)));
	}

}
