package jp.satoclinic.backend.news;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class NewsRepository {
    private static final RowMapper<NewsItem> ROW_MAPPER = NewsRepository::mapRow;

    private final JdbcTemplate jdbc;

    public NewsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<NewsItem> findPublished() {
        return jdbc.query("""
                SELECT id, title, body, announcement_date, updated_at, published
                FROM announcements
                WHERE published = TRUE
                ORDER BY announcement_date DESC, id DESC
                LIMIT 5
                """, ROW_MAPPER);
    }

    public List<NewsItem> findAll() {
        return jdbc.query("""
                SELECT id, title, body, announcement_date, updated_at, published
                FROM announcements
                ORDER BY published DESC, announcement_date DESC, id DESC
                """, ROW_MAPPER);
    }

    public Optional<NewsItem> findById(long id) {
        return jdbc.query("""
                SELECT id, title, body, announcement_date, updated_at, published
                FROM announcements WHERE id = ?
                """, ROW_MAPPER, id).stream().findFirst();
    }

    public long countPublished() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM announcements WHERE published = TRUE", Long.class);
        return count == null ? 0 : count;
    }

    public Optional<Long> findOldestPublishedId() {
        return jdbc.query("""
                SELECT id FROM announcements
                WHERE published = TRUE
                ORDER BY announcement_date ASC, id ASC
                LIMIT 1
                """, (rs, rowNum) -> rs.getLong("id")).stream().findFirst();
    }

    public NewsItem insert(NewsRequest request, boolean published) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        PreparedStatementCreator statement = connection -> {
            var prepared = connection.prepareStatement("""
                    INSERT INTO announcements (title, body, announcement_date, updated_at, published)
                    VALUES (?, ?, ?, ?, ?)
                    """, new String[] {"id"});
            prepared.setString(1, request.title().trim());
            prepared.setString(2, request.body().trim());
            prepared.setObject(3, request.announcementDate());
            prepared.setObject(4, request.updatedAt() == null ? java.time.LocalDateTime.now() : request.updatedAt());
            prepared.setBoolean(5, published);
            return prepared;
        };
        jdbc.update(statement, keyHolder);
        Number generatedId = (Number) keyHolder.getKeyList().get(0).values().iterator().next();
        long id = generatedId.longValue();
        return findById(id).orElseThrow();
    }

    public Optional<NewsItem> update(long id, NewsRequest request, boolean published) {
        int changed = jdbc.update("""
                UPDATE announcements
                SET title = ?, body = ?, announcement_date = ?, updated_at = ?, published = ?
                WHERE id = ?
                """, request.title().trim(), request.body().trim(), request.announcementDate(),
                request.updatedAt() == null ? java.time.LocalDateTime.now() : request.updatedAt(), published, id);
        return changed == 0 ? Optional.empty() : findById(id);
    }

    public boolean setPublished(long id, boolean published) {
        return jdbc.update("UPDATE announcements SET published = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", published, id) > 0;
    }

    public boolean delete(long id) {
        return jdbc.update("DELETE FROM announcements WHERE id = ?", id) > 0;
    }

    private static NewsItem mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new NewsItem(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("body"),
                rs.getDate("announcement_date").toLocalDate(),
                rs.getTimestamp("updated_at").toLocalDateTime(),
                rs.getBoolean("published"));
    }
}
