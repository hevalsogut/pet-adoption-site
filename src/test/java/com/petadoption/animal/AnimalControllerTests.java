package com.petadoption.animal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

// Each test rolls back, so the rows it creates do not leak into other tests.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnimalControllerTests {

	private static final String VALID_ANIMAL = """
			{"name": "Luna", "species": "DOG", "breed": "Kangal", "age": 3,
			 "description": "Calm, good with children."}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnimalRepository animalRepository;

	// --- create ---

	@ParameterizedTest
	@CsvSource({ "staff, staff", "manager, manager" })
	void staffAndManagerCanCreateAnAnimal(String username, String password) throws Exception {
		mockMvc.perform(json(post("/api/animals"), VALID_ANIMAL).with(httpBasic(username, password)))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", endsWith("/api/animals/" + onlyAnimal().getId())))
			.andExpect(jsonPath("$.id").value(onlyAnimal().getId()))
			.andExpect(jsonPath("$.name").value("Luna"))
			.andExpect(jsonPath("$.species").value("DOG"))
			.andExpect(jsonPath("$.breed").value("Kangal"))
			.andExpect(jsonPath("$.age").value(3))
			.andExpect(jsonPath("$.description").value("Calm, good with children."))
			.andExpect(jsonPath("$.status").value("AVAILABLE"))
			.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	void newAnimalStartsAvailableEvenIfTheRequestSendsAStatus() throws Exception {
		String body = """
				{"name": "Luna", "species": "DOG", "status": "ADOPTED"}
				""";

		mockMvc.perform(json(post("/api/animals"), body).with(httpBasic("staff", "staff")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("AVAILABLE"));

		assertThat(onlyAnimal().getStatus()).isEqualTo(AnimalStatus.AVAILABLE);
	}

	@Test
	void optionalFieldsCanBeLeftOut() throws Exception {
		mockMvc.perform(json(post("/api/animals"), """
				{"name": "Boncuk", "species": "CAT"}
				""").with(httpBasic("staff", "staff")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.breed").doesNotExist())
			.andExpect(jsonPath("$.age").doesNotExist());
	}

	@Test
	void applicantCannotCreateAnAnimal() throws Exception {
		long before = animalRepository.count();

		mockMvc.perform(json(post("/api/animals"), VALID_ANIMAL).with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());

		assertThat(animalRepository.count()).isEqualTo(before);
	}

	@Test
	void applicantGets403EvenWithAnInvalidBody() throws Exception {
		mockMvc.perform(json(post("/api/animals"), "{}").with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());
	}

	@Test
	void createWithoutLoginReturns401() throws Exception {
		long before = animalRepository.count();

		mockMvc.perform(json(post("/api/animals"), VALID_ANIMAL))
			.andExpect(status().isUnauthorized());

		assertThat(animalRepository.count()).isEqualTo(before);
	}

	@ParameterizedTest(name = "{0}")
	@CsvSource(delimiter = '|', textBlock = """
			missing name         | {"species": "DOG"}                                   | name
			blank name           | {"name": "  ", "species": "DOG"}                     | name
			missing species      | {"name": "Luna"}                                     | species
			name too long        | {"name": "%s", "species": "DOG"}                     | name
			breed too long       | {"name": "Luna", "species": "DOG", "breed": "%s"}    | breed
			negative age         | {"name": "Luna", "species": "DOG", "age": -1}        | age
			""")
	void invalidInputReturns400AndSavesNothing(String caseName, String body, String field) throws Exception {
		long before = animalRepository.count();

		mockMvc.perform(json(post("/api/animals"), body.formatted("x".repeat(101)))
				.with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.title").value("Invalid request"))
			.andExpect(jsonPath("$.errors." + field).isString());

		assertThat(animalRepository.count()).isEqualTo(before);
	}

	@Test
	void descriptionLongerThan2000CharactersReturns400() throws Exception {
		String body = """
				{"name": "Luna", "species": "DOG", "description": "%s"}
				""".formatted("x".repeat(2001));

		mockMvc.perform(json(post("/api/animals"), body).with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.description").isString());
	}

	@Test
	void malformedJsonReturns400() throws Exception {
		mockMvc.perform(json(post("/api/animals"), """
				{"name": "Luna", "species": "DOG", "age": "three"}
				""").with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.title").value("Invalid request"));
	}

	// --- edit ---

	@ParameterizedTest
	@CsvSource({ "staff, staff", "manager, manager" })
	void staffAndManagerCanEditAnAnimal(String username, String password) throws Exception {
		Long id = savedAnimal().getId();

		mockMvc.perform(json(put("/api/animals/{id}", id), """
				{"name": "Luna", "species": "DOG", "breed": "Akbash", "age": 4,
				 "description": "Needs a garden."}
				""").with(httpBasic(username, password)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.breed").value("Akbash"))
			.andExpect(jsonPath("$.age").value(4))
			.andExpect(jsonPath("$.description").value("Needs a garden."));

		Animal stored = animalRepository.findById(id).orElseThrow();
		assertThat(stored.getBreed()).isEqualTo("Akbash");
		assertThat(stored.getAge()).isEqualTo(4);
	}

	@Test
	void editDoesNotChangeTheStatus() throws Exception {
		Animal animal = savedAnimal();
		animal.changeStatus(AnimalStatus.ON_HOLD, "Application approved");
		animalRepository.flush();

		mockMvc.perform(json(put("/api/animals/{id}", animal.getId()), """
				{"name": "Luna", "species": "DOG", "status": "AVAILABLE"}
				""").with(httpBasic("staff", "staff")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ON_HOLD"));
	}

	@Test
	void editingAnUnknownIdReturns404() throws Exception {
		mockMvc.perform(json(put("/api/animals/{id}", 999_999), VALID_ANIMAL).with(httpBasic("staff", "staff")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Animal 999999 was not found."));
	}

	@Test
	void applicantCannotEditAnAnimal() throws Exception {
		Long id = savedAnimal().getId();

		mockMvc.perform(json(put("/api/animals/{id}", id), """
				{"name": "Changed", "species": "DOG"}
				""").with(httpBasic("applicant", "applicant")))
			.andExpect(status().isForbidden());

		assertThat(animalRepository.findById(id).orElseThrow().getName()).isEqualTo("Luna");
	}

	@Test
	void invalidEditReturns400AndChangesNothing() throws Exception {
		Long id = savedAnimal().getId();

		mockMvc.perform(json(put("/api/animals/{id}", id), """
				{"name": "", "species": "DOG", "age": -2}
				""").with(httpBasic("staff", "staff")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.name").isString())
			.andExpect(jsonPath("$.errors.age").isString());

		Animal stored = animalRepository.findById(id).orElseThrow();
		assertThat(stored.getName()).isEqualTo("Luna");
		assertThat(stored.getAge()).isEqualTo(3);
	}

	// --- helpers ---

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private Animal savedAnimal() {
		return animalRepository.saveAndFlush(new Animal("Luna", "DOG", "Kangal", 3, "Calm."));
	}

	private Animal onlyAnimal() {
		return animalRepository.findAll().stream()
			.filter(animal -> animal.getName().equals("Luna"))
			.reduce((first, second) -> {
				throw new IllegalStateException("More than one animal named Luna");
			})
			.orElseThrow();
	}

}
