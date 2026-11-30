package jp.satoclinic.backend.news;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NewsController {
    private final NewsService service;

    public NewsController(NewsService service) {
        this.service = service;
    }

    @GetMapping("/api/news")
    public List<NewsItem> published() {
        return service.getPublished();
    }

    @GetMapping("/api/admin/news")
    public List<NewsItem> all() {
        return service.getAll();
    }

    @PostMapping("/api/admin/news")
    @ResponseStatus(HttpStatus.CREATED)
    public NewsItem create(@Valid @RequestBody NewsRequest request) {
        return service.create(request);
    }

    @PutMapping("/api/admin/news/{id}")
    public NewsItem update(@PathVariable long id, @Valid @RequestBody NewsRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/api/admin/news/{id}/publication")
    public NewsItem setPublication(@PathVariable long id, @RequestParam boolean published) {
        return service.setPublished(id, published);
    }

    @DeleteMapping("/api/admin/news/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
