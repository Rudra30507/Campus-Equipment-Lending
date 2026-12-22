package edu.sst.campusequipmentlending;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
@AutoConfigureMockMvc
class CampusEquipmentLendingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EquipmentItemRepository itemRepository;

    @Autowired
    private LendingDeskProfileRepository profileRepository;

    @BeforeEach
    void cleanDatabase() {
        itemRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void walkthroughCreateSearchAndRetrieveByOwner() throws Exception {
        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Media Lab Lending Desk",
                                  "email": "media-desk@example.test",
                                  "equipmentSummary": "Camera and audio equipment",
                                  "supportedCategories": ["media"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.deskName", is("Media Lab Lending Desk")))
                .andExpect(jsonPath("$.email", is("media-desk@example.test")))
                .andExpect(jsonPath("$.equipmentSummary", is("Camera and audio equipment")))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("media")))
                .andReturn();

        Number profileIdNum = JsonPath.read(profileResult.getResponse().getContentAsString(), "$.id");
        long profileId = profileIdNum.longValue();

        MvcResult itemResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Camera CAM-014",
                                  "description": "Mirrorless camera kit with battery and bag",
                                  "categories": ["camera"],
                                  "ownerId": %d
                                }
                                """.formatted(profileId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.assetName", is("Camera CAM-014")))
                .andExpect(jsonPath("$.description", is("Mirrorless camera kit with battery and bag")))
                .andExpect(jsonPath("$.categories", containsInAnyOrder("camera")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)))
                .andReturn();

        Number itemIdNum = JsonPath.read(itemResult.getResponse().getContentAsString(), "$.id");
        long itemId = itemIdNum.longValue();

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName", is("Media Lab Lending Desk")));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName", is("Camera CAM-014")));

        // mixed-case complete tag matching
        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) profileId)));

        mockMvc.perform(get("/api/listings/search").param("tag", "CaMeRa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) itemId)));

        // partial tag should not match and unknown tag returns an empty array
        mockMvc.perform(get("/api/listings/search").param("tag", "cam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) itemId)));
    }

    @Test
    void profileReplaceAndPatchPreserveIdAndUnchangedFields() throws Exception {
        long profileId = createProfile("Media Lab", "media@example.test", "Cameras", "[\"media\", \"MEDIA\", \"audio\"]");

        // verify duplicate tag was deduplicated and search still returns record once
        mockMvc.perform(get("/api/profiles/search").param("tag", "media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].supportedCategories", hasSize(2)));

        // PUT replaces full editable state while keeping the same generated ID and same email
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Media & Film Desk",
                                  "email": "media@example.test",
                                  "equipmentSummary": "Cameras, tripods, and mics",
                                  "supportedCategories": ["camera", "audio"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.deskName", is("Media & Film Desk")))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("camera", "audio")));

        // PATCH updates only deskName and ignores explicit null for email
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Central Media Desk",
                                  "email": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) profileId)))
                .andExpect(jsonPath("$.deskName", is("Central Media Desk")))
                .andExpect(jsonPath("$.email", is("media@example.test")))
                .andExpect(jsonPath("$.equipmentSummary", is("Cameras, tripods, and mics")))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("camera", "audio")));
    }

    @Test
    void listingReplaceAndPatchUpdateFieldsAndOwnerCorrectly() throws Exception {
        long deskOne = createProfile("Desk One", "one@example.test", "Audio gear", "[\"audio\"]");
        long deskTwo = createProfile("Desk Two", "two@example.test", "Robotics kits", "[\"robotics\"]");
        long itemId = createListing("Zoom H6", "Portable audio recorder", "[\"audio\", \"recorder\"]", deskOne);

        mockMvc.perform(patch("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Portable 6-track audio recorder with XY mic"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) itemId)))
                .andExpect(jsonPath("$.assetName", is("Zoom H6")))
                .andExpect(jsonPath("$.description", is("Portable 6-track audio recorder with XY mic")))
                .andExpect(jsonPath("$.ownerId", is((int) deskOne)));

        mockMvc.perform(put("/api/listings/{id}", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Zoom H6 Kit",
                                  "description": "Updated kit moved to desk two",
                                  "categories": ["audio", "field-recording"],
                                  "ownerId": %d
                                }
                                """.formatted(deskTwo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) itemId)))
                .andExpect(jsonPath("$.assetName", is("Zoom H6 Kit")))
                .andExpect(jsonPath("$.ownerId", is((int) deskTwo)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", deskOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", deskTwo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) itemId)));
    }

    @Test
    void validationConflictsAndNotFoundErrorsReturnExpectedStatuses() throws Exception {
        long deskOne = createProfile("Media Lab", "media@example.test", "Cameras", "[\"media\"]");
        long deskTwo = createProfile("Workshop Desk", "workshop@example.test", "Toolkits", "[\"tools\"]");

        // 409 on duplicate email (case-insensitive) during POST, PUT, and PATCH
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Duplicate Desk",
                                  "email": "MEDIA@EXAMPLE.TEST",
                                  "equipmentSummary": "Duplicate test",
                                  "supportedCategories": ["media"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", deskTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "media@example.test"
                                }
                                """))
                .andExpect(status().isConflict());

        // 400 on invalid input
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "",
                                  "email": "not-an-email",
                                  "equipmentSummary": "Summary",
                                  "supportedCategories": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        // 404 on missing profile, missing listing, and unknown owner
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Orphan Mic",
                                  "description": "Should fail because owner does not exist",
                                  "categories": ["audio"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    private long createProfile(String name, String email, String summary, String categoriesJson) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "%s",
                                  "email": "%s",
                                  "equipmentSummary": "%s",
                                  "supportedCategories": %s
                                }
                                """.formatted(name, email, summary, categoriesJson)))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(res.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createListing(String assetName, String description, String categoriesJson, long ownerId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "%s",
                                  "description": "%s",
                                  "categories": %s,
                                  "ownerId": %d
                                }
                                """.formatted(assetName, description, categoriesJson, ownerId)))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(res.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
