package jp.satoclinic.backend.news;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NewsService {
    private static final long PUBLIC_LIMIT = 5;

    private final NewsRepository repository;

    public NewsService(NewsRepository repository) {
        this.repository = repository;
    }

    public List<NewsItem> getPublished() {
        return repository.findPublished();
    }

    public List<NewsItem> getAll() {
        return repository.findAll();
    }

    @Transactional
    public NewsItem create(NewsRequest request) {
        while (repository.countPublished() >= PUBLIC_LIMIT) {
            long oldestId = repository.findOldestPublishedId()
                    .orElseThrow(() -> new IllegalStateException("Published count did not match published records"));
            repository.setPublished(oldestId, false);
        }
        return repository.insert(request, request.published() == null || request.published());
    }

    @Transactional
    public NewsItem update(long id, NewsRequest request) {
        boolean published = request.published() == null || request.published();
        return repository.update(id, request, published)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "お知らせが見つかりません。"));
    }

    @Transactional
    public NewsItem setPublished(long id, boolean published) {
        if (!repository.setPublished(id, published)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "お知らせが見つかりません。");
        }
        return repository.findById(id).orElseThrow();
    }

    @Transactional
    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "お知らせが見つかりません。");
        }
    }
}
