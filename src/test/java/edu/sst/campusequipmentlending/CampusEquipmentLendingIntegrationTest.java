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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
        long profileId = createProfile(
                "Media Lab Lending Desk",
                "media-desk@example.test",
                "Camera and audio equipment",
                "[\"media\"]"
        );

        long itemId = createListing(
                "Camera CAM-014",
                "Mirrorless camera kit with battery and bag",
                "[\"camera\"]",
                profileId
        );

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(10)))
                .andExpect(jsonPath("$.totalElements", is(1)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName", is("Media Lab Lending Desk")));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        mockMvc.perform(get("/api/listings/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetName", is("Camera CAM-014")));

        mockMvc.perform(get("/api/profiles/search").param("tag", "MEDIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) profileId)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        mockMvc.perform(get("/api/listings/search").param("tag", "  CaMeRa  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) itemId)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        // partial tag should not match and empty results have first=true, last=true, totalPages=0
        mockMvc.perform(get("/api/listings/search").param("tag", "cam").param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(3)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) itemId)))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    void paginationSortsAscendingAndHandlesOutOfRangePages() throws Exception {
        long p1 = createProfile("Desk A", "a@example.test", "Audio and cameras", "[\"media\", \"MEDIA\", \"audio\"]");
        long p2 = createProfile("Desk B", "b@example.test", "Video gear and lights", "[\"media\", \"video\"]");
        long p3 = createProfile("Desk C", "c@example.test", "Lab toolkits and cables", "[\"tools\"]");

        long i1 = createListing("Camera 1", "First camera kit", "[\"camera\", \"photo\"]", p1);
        long i2 = createListing("Camera 2", "Second camera kit", "[\"camera\", \"video\"]", p1);
        long i3 = createListing("Camera 3", "Third camera kit", "[\"camera\"]", p2);

        // /api/profiles sorted by id ascending, size=2
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains((int) p1, (int) p2)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(false)));

        mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains((int) p3)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // out-of-range page for non-empty collection
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page", is(5)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.first", is(false)))
                .andExpect(jsonPath("$.last", is(true)));

        // distinct count check for tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "media").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is((int) p1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        // /api/listings, /api/listings/search, /api/listings/by-owner/{ownerId}
        mockMvc.perform(get("/api/listings").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains((int) i1, (int) i2)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        mockMvc.perform(get("/api/listings/search").param("tag", "camera").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains((int) i3)))
                .andExpect(jsonPath("$.totalElements", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains((int) i1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));

        // existing owner with no listings returns empty page with first=true, last=true
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)))
                .andExpect(jsonPath("$.totalPages", is(0)))
                .andExpect(jsonPath("$.first", is(true)))
                .andExpect(jsonPath("$.last", is(true)));
    }

    @Test
    void patchSupportsNoOpClearTagsAndRejectsExplicitNull() throws Exception {
        long deskOne = createProfile("Media Lab", "media@example.test", "Camera kits", "[\"media\", \"camera\"]");
        long itemOne = createListing("Zoom H6", "Portable audio recorder", "[\"audio\", \"field\"]", deskOne);

        // empty PATCH body object is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deskName", is("Media Lab")))
                .andExpect(jsonPath("$.supportedCategories", containsInAnyOrder("media", "camera")));

        // explicit null for required details in PATCH returns 400 and leaves data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.path", is("/api/profiles/" + deskOne)))
                .andExpect(jsonPath("$.errors", hasKey("email")));

        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supportedCategories\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("supportedCategories")));

        mockMvc.perform(patch("/api/listings/{id}", itemOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        // [] clears tags in PATCH
        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supportedCategories\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)))
                .andExpect(jsonPath("$.email", is("media@example.test")));

        mockMvc.perform(patch("/api/listings/{id}", itemOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categories\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasSize(0)))
                .andExpect(jsonPath("$.assetName", is("Zoom H6")));

        // PUT with [] is also allowed (0 to 10 tags)
        mockMvc.perform(put("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "  Media Lab Updated  ",
                                  "email": "  media@example.test  ",
                                  "equipmentSummary": "  Updated camera kits  ",
                                  "supportedCategories": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) deskOne)))
                .andExpect(jsonPath("$.deskName", is("Media Lab Updated")))
                .andExpect(jsonPath("$.email", is("media@example.test")))
                .andExpect(jsonPath("$.equipmentSummary", is("Updated camera kits")))
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)));
    }

    @Test
    void validationBoundaryRulesErrorsAndHttpStatuses() throws Exception {
        long deskOne = createProfile("Media Lab", "media@example.test", "Cameras and lenses", "[\"media\"]");
        long deskTwo = createProfile("Audio Desk", "audio@example.test", "Microphones and cables", "[\"audio\"]");

        // trimmed-length boundary violation: "   a   " trims to 1 char, "  abcd  " trims to 4 chars
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "   a   ",
                                  "email": "not-an-email",
                                  "equipmentSummary": "  abcd  ",
                                  "supportedCategories": ["   "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.path", is("/api/profiles")))
                .andExpect(jsonPath("$.errors", hasKey("deskName")))
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("equipmentSummary")))
                .andExpect(jsonPath("$.errors", hasKey("supportedCategories[0]")));

        // more than 10 tags rejected on PUT
        mockMvc.perform(put("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Valid Desk",
                                  "email": "media@example.test",
                                  "equipmentSummary": "Valid summary",
                                  "supportedCategories": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("supportedCategories")));

        // valid boundary values after trimming: 2-char name, 5-char summary, 40-char tag
        String tag40 = "t".repeat(40);
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "  AB  ",
                                  "email": "edge@example.test",
                                  "equipmentSummary": "  12345  ",
                                  "supportedCategories": ["  %s  "]
                                }
                                """.formatted(tag40)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deskName", is("AB")))
                .andExpect(jsonPath("$.equipmentSummary", is("12345")))
                .andExpect(jsonPath("$.supportedCategories[0]", is(tag40)));

        // PATCH blank email fails (empty string must not slip past @Email)
        mockMvc.perform(patch("/api/profiles/{id}", deskOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("email")));

        // tag > 40 chars on search route returns 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tag")));

        // invalid path IDs and paging params
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors", hasKey("id")));

        mockMvc.perform(get("/api/listings/by-owner/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("ownerId")));

        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("page")))
                .andExpect(jsonPath("$.errors", hasKey("size")));

        // missing required tag param and wrong type
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tag")));

        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("id")));

        // malformed JSON and wrong field type
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetName\":\"Cam\",\"description\":\"Valid desc\",\"categories\":[],\"ownerId\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        // 409 duplicate email on POST, PUT, and PATCH
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Dup Desk",
                                  "email": "MEDIA@EXAMPLE.TEST",
                                  "equipmentSummary": "Duplicate check",
                                  "supportedCategories": ["media"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(put("/api/profiles/{id}", deskTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deskName": "Audio Desk",
                                  "email": "media@example.test",
                                  "equipmentSummary": "Microphones and cables",
                                  "supportedCategories": ["audio"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        mockMvc.perform(patch("/api/profiles/{id}", deskTwo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"media@example.test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // 404 missing resources (including syntactically valid unknown owner ID)
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetName": "Orphan Mic",
                                  "description": "Missing owner should be 404",
                                  "categories": ["audio"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        // framework HTTP statuses preserved (405 and 415)
        mockMvc.perform(delete("/api/profiles/{id}", deskOne))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status", is(405)))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status", is(415)))
                .andExpect(jsonPath("$.errors").isEmpty());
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
