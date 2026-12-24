package edu.sst.volunteershifthub;

import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class VolunteerShiftHubIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrganizerProfileRepository profileRepository;

    @Autowired
    private VolunteerShiftRepository shiftRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        shiftRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void sampleWalkthroughAndSearchWorkEndToEnd() throws Exception {
        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "River Cleanup Collective",
                                  "email": "river-team@example.test",
                                  "mission": "Organizes riverside cleanups",
                                  "causes": ["environment"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name", is("River Cleanup Collective")))
                .andExpect(jsonPath("$.email", is("river-team@example.test")))
                .andExpect(jsonPath("$.mission", is("Organizes riverside cleanups")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment")))
                .andReturn();

        long profileId = extractId(profileResult);

        MvcResult shiftResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Riverside sorting shift",
                                  "description": "Saturday 09:00 at the east entrance",
                                  "tags": ["cleanup"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Riverside sorting shift")))
                .andExpect(jsonPath("$.description", is("Saturday 09:00 at the east entrance")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("cleanup")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)))
                .andReturn();

        long shiftId = extractId(shiftResult);

        // List all & retrieve by ID (confirm DTO fields)
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) profileId)))
                .andExpect(jsonPath("$[0].name", is("River Cleanup Collective")));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.email", is("river-team@example.test")));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) shiftId)))
                .andExpect(jsonPath("$[0].ownerId", is((int) profileId)));

        mockMvc.perform(get("/api/listings/{id}", shiftId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) shiftId)))
                .andExpect(jsonPath("$.title", is("Riverside sorting shift")));

        // Mixed-case complete-tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) profileId)));

        mockMvc.perform(get("/api/listings/search").param("tag", "ClEaNuP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) shiftId)));

        // Partial tag and unmatched tag must return empty array
        mockMvc.perform(get("/api/profiles/search").param("tag", "env"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Retrieve listing through owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) shiftId)))
                .andExpect(jsonPath("$[0].ownerId", is((int) profileId)));
    }

    @Test
    void putReplacesFullStateAndPatchPreservesOmittedOrNullFields() throws Exception {
        long profileId = createSampleProfile("Eco Group", "eco@example.test");
        long shiftId = createSampleShift("Park Planting", "Sunday 08:00", profileId);

        // PATCH profile: update only mission; explicit null for name/email/causes preserves existing values
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "mission": "Updated riverside & park mission"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.name", is("Eco Group")))
                .andExpect(jsonPath("$.email", is("eco@example.test")))
                .andExpect(jsonPath("$.mission", is("Updated riverside & park mission")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("environment")));

        // PUT profile: full editable state replacement
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Eco Group Intl",
                                  "email": "eco-intl@example.test",
                                  "mission": "Global conservation",
                                  "causes": ["conservation", "forestry"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.name", is("Eco Group Intl")))
                .andExpect(jsonPath("$.email", is("eco-intl@example.test")))
                .andExpect(jsonPath("$.causes", containsInAnyOrder("conservation", "forestry")));

        // PATCH shift: update only title
        mockMvc.perform(patch("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Park Tree Planting"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) shiftId)))
                .andExpect(jsonPath("$.title", is("Park Tree Planting")))
                .andExpect(jsonPath("$.description", is("Sunday 08:00")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)));

        // PUT shift: full editable state replacement
        mockMvc.perform(put("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Watershed Cleanup",
                                  "description": "Monday 10:00 at Gate B",
                                  "tags": ["water", "cleanup"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) shiftId)))
                .andExpect(jsonPath("$.title", is("Watershed Cleanup")))
                .andExpect(jsonPath("$.description", is("Monday 10:00 at Gate B")))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("water", "cleanup")));
    }

    @Test
    void errorCasesReturnExpectedStatusCodes() throws Exception {
        long profileId = createSampleProfile("Org One", "org1@example.test");
        createSampleProfile("Org Two", "org2@example.test");

        // 409 Conflict on duplicate email (case-insensitive)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Org",
                                  "email": "ORG1@EXAMPLE.TEST",
                                  "mission": "Test",
                                  "causes": ["environment"]
                                }
                                """))
                .andExpect(status().isConflict());

        // 409 Conflict on PUT/PATCH changing email to another profile's email
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ORG2@example.test"
                                }
                                """))
                .andExpect(status().isConflict());

        // 400 Bad Request on invalid input (POST and PATCH)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "mission": "Test",
                                  "causes": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        // 404 Not Found on missing profile, missing shift, missing owner
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan Shift",
                                  "description": "Details",
                                  "tags": ["cleanup"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Existing owner with no listings returns 200 []
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Unknown owner returns 404
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());
    }

    private long createSampleProfile(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "mission": "Community support",
                                  "causes": ["environment"]
                                }
                                """.formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long createSampleShift(String title, String description, long ownerId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "%s",
                                  "tags": ["cleanup"],
                                  "ownerId": %d
                                }
                                """.formatted(title, description, ownerId)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long extractId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        String idToken = body.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");
        return Long.parseLong(idToken);
    }
}
