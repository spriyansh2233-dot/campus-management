package com.campusresolve.controller;

import com.campusresolve.repository.CategoryRepository;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryRepository categories;
    public CategoryController(CategoryRepository categories) { this.categories = categories; }
    public record CategoryView(Long id, String name) { }
    @GetMapping
    public List<CategoryView> list() {
        return categories.findAllByOrderByNameAsc().stream()
            .map(c -> new CategoryView(c.getId(), c.getName())).toList();
    }
}
