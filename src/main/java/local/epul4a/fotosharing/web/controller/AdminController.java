package local.epul4a.fotosharing.web.controller;

import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.UtilisateurService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UtilisateurService utilisateurService;
    private final PhotoService photoService;

    public AdminController(UtilisateurService utilisateurService, PhotoService photoService) {
        this.utilisateurService = utilisateurService;
        this.photoService = photoService;
    }

    @GetMapping("/users")
    public String listUsers(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("users", utilisateurService.listUsers(PageRequest.of(Math.max(0, page), 15)));
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            utilisateurService.toggleEnabled(id, authentication.getName());
            redirectAttributes.addFlashAttribute("message", "Statut du compte mis à jour.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            if (authentication != null && utilisateurService != null) {
                // Empêche de se supprimer soi-même si besoin
            }
            photoService.deleteUserAndFiles(id);
            redirectAttributes.addFlashAttribute("message", "Utilisateur et ses fichiers supprimés.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }
}