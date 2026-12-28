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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.MessageSource;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Test class for {@link VisitController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(VisitController.class)
@DisabledInNativeImage
@DisabledInAotMode
class VisitControllerTests {

	private static final int TEST_OWNER_ID = 1;

	private static final int TEST_PET_ID = 1;

	private static final int TEST_OTHER_PET_ID = 2;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MessageSource messageSource;

	@MockitoBean
	private OwnerRepository owners;

	@BeforeEach
	void init() {
		Owner owner = new Owner();
		Pet rex = new Pet();
		Pet mina = new Pet();
		owner.addPet(rex);
		owner.addPet(mina);
		rex.setId(TEST_PET_ID);
		mina.setId(TEST_OTHER_PET_ID);
		rex.setName("Rex");
		mina.setName("Mina");
		rex.addVisit(visitOn(pastBookedDate()));
		rex.addVisit(visitOn(bookedDate()));
		given(this.owners.findById(TEST_OWNER_ID)).willReturn(Optional.of(owner));
	}

	@Test
	void initNewVisitForm() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void initNewVisitFormBlocksPastDatesInCalendar() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("min=\"" + LocalDate.now() + "\"")));
	}

	@Test
	void initNewVisitFormBlocksDatesMoreThanOneYearAheadInCalendar() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("max=\"" + lastAcceptedDate() + "\"")));
	}

	@Test
	void processNewVisitFormSuccess() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("name", "George")
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormHasErrors() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID).param("name",
					"George"))
			.andExpect(model().attributeHasErrors("visit"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormSuccessWhenVisitDateIsToday() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", LocalDate.now().toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenVisitDateIsInPast() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", LocalDate.now().minusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrors("visit", "date"))
			.andExpect(model().attributeHasFieldErrorCode("visit", "date", "typeMismatch.visitDate"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));

		verify(this.owners, never()).save(any());
	}

	@Test
	void processNewVisitFormHasErrorsWhenVisitDateIsEmpty() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID).param("date", "")
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrors("visit", "date"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));

		verify(this.owners, never()).save(any());
	}

	@Test
	void processNewVisitFormHasErrorsWhenPetAlreadyHasVisitOnSameDay() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", bookedDate().toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrors("visit", "date"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));

		verify(this.owners, never()).save(any());
	}

	@Test
	void processNewVisitFormSuccessWhenOtherPetHasVisitOnSameDay() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_OTHER_PET_ID)
				.param("date", bookedDate().toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormSuccessWhenPetHasVisitOnPreviousDay() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", bookedDate().plusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormSuccessWhenPetHasOldVisitWithoutDate() throws Exception {
		Owner owner = this.owners.findById(TEST_OWNER_ID).orElseThrow();
		owner.addVisit(TEST_PET_ID, visitOn(null));

		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", bookedDate().plusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormHasOnlyPastDateErrorWhenPastDateIsAlreadyBooked() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", pastBookedDate().toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeErrorCount("visit", 1))
			.andExpect(model().attributeHasFieldErrorCode("visit", "date", "typeMismatch.visitDate"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormKeepsDescriptionErrorWhenPastDateIsAlreadyBooked() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", pastBookedDate().toString())
				.param("description", ""))
			.andExpect(model().attributeErrorCount("visit", 2))
			.andExpect(model().attributeHasFieldErrorCode("visit", "date", "typeMismatch.visitDate"))
			.andExpect(model().attributeHasFieldErrors("visit", "description"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormSuccessWhenVisitDateIsExactlyOneYearAhead() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", lastAcceptedDate().toString())
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));

		verify(this.owners).save(any());
	}

	@Test
	void processNewVisitFormHasErrorsWhenVisitDateIsMoreThanOneYearAhead() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", tooFarDate().toString())
				.param("description", "Visit Description"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"))
			.andExpect(model().attributeErrorCount("visit", 1))
			.andExpect(model().attributeHasFieldErrors("visit", "date"));

		verify(this.owners, never()).save(any());
	}

	@Test
	void processNewVisitFormHasOnlyTooFarDateErrorWhenTooFarDateIsAlreadyBooked() throws Exception {
		Owner owner = this.owners.findById(TEST_OWNER_ID).orElseThrow();
		owner.addVisit(TEST_PET_ID, visitOn(tooFarDate()));

		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", tooFarDate().toString())
				.param("description", "Visit Description"))
			.andExpect(status().isOk())
			.andExpect(model().attributeErrorCount("visit", 1));

		assertThat(visitDateMessage(tooFarDate().toString(), "en"))
			.isEqualTo("Visit date cannot be more than one year ahead");
	}

	@Test
	void processNewVisitFormKeepsDescriptionErrorWhenVisitDateIsMoreThanOneYearAhead() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", tooFarDate().toString())
				.param("description", ""))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"))
			.andExpect(model().attributeErrorCount("visit", 2))
			.andExpect(model().attributeHasFieldErrors("visit", "date", "description"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenDescriptionIsTooLong() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("name", "George")
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "a".repeat(256)))
			.andExpect(model().attributeHasFieldErrors("visit", "description"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void pastDateMessageInEnglish() throws Exception {
		assertThat(visitDateMessage(LocalDate.now().minusDays(1).toString(), "en"))
			.isEqualTo("Visit date cannot be in the past");
	}

	@Test
	void alreadyBookedDateMessageInEnglish() throws Exception {
		assertThat(visitDateMessage(bookedDate().toString(), "en")).isEqualTo("A pet can only have one visit per day");
	}

	@Test
	void emptyDateMessageInEnglish() throws Exception {
		assertThat(visitDateMessage("", "en")).isEqualTo("Visit date is required");
	}

	@ParameterizedTest
	@ValueSource(strings = { "de", "es", "fa", "hi", "ja", "ko", "pt", "ru", "tr" })
	void emptyDateMessageIsTranslated(String language) throws Exception {
		assertThat(visitDateMessage("", language)).isNotBlank().isNotEqualTo(visitDateMessage("", "en"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "de", "es", "fa", "hi", "ja", "ko", "pt", "ru", "tr" })
	void alreadyBookedDateMessageIsTranslated(String language) throws Exception {
		String date = bookedDate().toString();
		assertThat(visitDateMessage(date, language)).isNotBlank().isNotEqualTo(visitDateMessage(date, "en"));
	}

	@Test
	void tooFarDateMessageInEnglish() throws Exception {
		assertThat(visitDateMessage(tooFarDate().toString(), "en"))
			.isEqualTo("Visit date cannot be more than one year ahead");
	}

	@ParameterizedTest
	@ValueSource(strings = { "de", "es", "fa", "hi", "ja", "ko", "pt", "ru", "tr" })
	void tooFarDateMessageIsTranslated(String language) throws Exception {
		String date = tooFarDate().toString();
		assertThat(visitDateMessage(date, language)).isNotBlank().isNotEqualTo(visitDateMessage(date, "en"));
	}

	private String visitDateMessage(String date, String language) throws Exception {
		Map<String, Object> model = mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID).param("date", date)
				.param("description", "Visit Description"))
			.andReturn()
			.getModelAndView()
			.getModel();
		BindingResult result = (BindingResult) model.get(BindingResult.MODEL_KEY_PREFIX + "visit");
		assertThat(result).as("binding result of the redisplayed form").isNotNull();
		FieldError error = result.getFieldError("date");
		assertThat(error).as("error on the visit date").isNotNull();
		return this.messageSource.getMessage(error, Locale.forLanguageTag(language));
	}

	private static LocalDate bookedDate() {
		return LocalDate.now().plusDays(10);
	}

	private static LocalDate pastBookedDate() {
		return LocalDate.now().minusDays(10);
	}

	private static LocalDate lastAcceptedDate() {
		return LocalDate.now().plusYears(1);
	}

	private static LocalDate tooFarDate() {
		return lastAcceptedDate().plusDays(1);
	}

	private static Visit visitOn(LocalDate date) {
		Visit visit = new Visit();
		visit.setDate(date);
		return visit;
	}

}
