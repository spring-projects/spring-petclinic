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

package org.springframework.samples.petclinic.system;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(WelcomeController.class)
@DisabledInNativeImage
@DisabledInAotMode
class WelcomeControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void welcome() throws Exception {
		mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("welcome"));
	}

	@Test
	void navigationNamesAndInitialState() throws Exception {
		assertNavigation(get("/"), "Toggle navigation", "Home");
	}

	@Test
	void navigationNamesInSpanish() throws Exception {
		assertNavigation(get("/").param("lang", "es"), "Mostrar u ocultar la navegación", "Inicio");
	}

	private void assertNavigation(MockHttpServletRequestBuilder request, String toggleName, String homeName)
			throws Exception {
		String html = mockMvc.perform(request)
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertThat(html).as("navigation toggle name and initial state")
			.containsPattern("<button(?=\\s)(?=[^>]*\\sdata-bs-target=\"#main-navbar\")" + "(?=[^>]*\\saria-label=\""
					+ Pattern.quote(toggleName) + "\")[^>]*\\saria-expanded=\"false\"[^>]*>");
		assertThat(html).as("logo link name")
			.containsPattern("<a(?=\\s)(?=[^>]*\\sclass=\"navbar-brand\")" + "[^>]*\\saria-label=\""
					+ Pattern.quote(homeName) + "\"[^>]*>");
	}

}
