package jp.satoclinic.backend.news;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:news;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.security.user.name=news-admin",
        "spring.security.user.password={noop}test-only-password"
})
@AutoConfigureMockMvc
class NewsFeatureIntegrationTest {
    private static final String ADMIN = "news-admin";
    private static final String PASSWORD = "test-only-password";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void clearAnnouncements() {
        jdbc.update("DELETE FROM announcements");
    }

    @Test
    void publicListAdminCrudArchiveLimitAndUnarchiveWork() throws Exception {
        mvc.perform(get("/api/news"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/news").header("Origin", "http://localhost:5500"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
        mvc.perform(get("/api/admin/news"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/news.html"))
                .andExpect(status().isUnauthorized());
        mvc.perform(admin(get("/admin/news.html")))
                .andExpect(status().isOk());

        for (int day = 1; day <= 6; day++) {
            create("お知らせ " + day, day, null, null)
                    .andExpect(status().isCreated());
        }

        List<NewsItem> published = readList(mvc.perform(get("/api/news")).andReturn());
        assertThat(published).hasSize(5);
        assertThat(published.get(0).title()).isEqualTo("お知らせ 6");
        assertThat(published.get(4).title()).isEqualTo("お知らせ 2");

        List<NewsItem> all = readList(mvc.perform(admin(get("/api/admin/news"))).andReturn());
        assertThat(all).hasSize(6);
        NewsItem archivedOldest = all.stream().filter(item -> item.title().equals("お知らせ 1")).findFirst().orElseThrow();
        assertThat(archivedOldest.published()).isFalse();

        mvc.perform(admin(put("/api/admin/news/{id}/publication?published=true", archivedOldest.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));
        assertThat(readList(mvc.perform(get("/api/news")).andReturn())).hasSize(5);

        create("お知らせ 7", 7, LocalDateTime.of(2026, 11, 30, 12, 0), null)
                .andExpect(status().isCreated());
        published = readList(mvc.perform(get("/api/news")).andReturn());
        assertThat(published).hasSize(5);
        assertThat(published.get(0).title()).isEqualTo("お知らせ 7");
        all = readList(mvc.perform(admin(get("/api/admin/news"))).andReturn());
        NewsItem manualDate = all.stream().filter(item -> item.title().equals("お知らせ 7")).findFirst().orElseThrow();
        assertThat(manualDate.updatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 30, 12, 0));

        NewsRequest edited = new NewsRequest("編集済み", "本文を編集しました。", LocalDate.of(2026, 11, 30),
                LocalDateTime.of(2026, 11, 29, 8, 30), true);
        mvc.perform(admin(put("/api/admin/news/{id}", manualDate.id())
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(edited))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("編集済み"))
                .andExpect(jsonPath("$.updatedAt").value("2026-11-29T08:30:00"));

        mvc.perform(admin(delete("/api/admin/news/{id}", manualDate.id())))
                .andExpect(status().isNoContent());
        assertThat(readList(mvc.perform(admin(get("/api/admin/news"))).andReturn()))
                .noneMatch(item -> item.id() == manualDate.id());
    }

    @Test
    void invalidInputIsRejectedAndAdminApiRequiresBasicAuthentication() throws Exception {
        NewsRequest invalid = new NewsRequest("  ", "本文", LocalDate.now(), null, true);
        mvc.perform(post("/api/admin/news").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(invalid)))
                .andExpect(status().isUnauthorized());
        mvc.perform(admin(post("/api/admin/news").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(invalid))))
                .andExpect(status().isBadRequest());
    }

    private org.springframework.test.web.servlet.ResultActions create(
            String title, int day, LocalDateTime updatedAt, Boolean published) throws Exception {
        NewsRequest request = new NewsRequest(title, "本文 " + day, LocalDate.of(2026, 11, day), updatedAt, published);
        return mvc.perform(admin(post("/api/admin/news").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request))));
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder builder) {
        return builder.with(httpBasic(ADMIN, PASSWORD));
    }

    private List<NewsItem> readList(MvcResult result) throws Exception {
        return objectMapper.readValue(result.getResponse().getContentAsByteArray(), new TypeReference<>() {});
    }
}
