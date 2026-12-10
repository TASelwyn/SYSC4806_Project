package tech.selwyn.sysc4806project.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import tech.selwyn.sysc4806project.service.CatalogService;

@Controller
public class AdminPageController {
    private final CatalogService catalogService;

    public AdminPageController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/books")
    public String manageBooks(Model model) {
        model.addAttribute("books", catalogService.getAllBooks());
        return "admin/books";
    }
}
