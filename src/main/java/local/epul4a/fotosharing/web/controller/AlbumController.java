package local.epul4a.fotosharing.web.controller;

import local.epul4a.fotosharing.domain.Album;
import local.epul4a.fotosharing.service.AlbumService;
import local.epul4a.fotosharing.web.dto.AlbumDetailDTO;
import local.epul4a.fotosharing.web.dto.AlbumSummaryDTO;
import local.epul4a.fotosharing.web.mapper.WebMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/albums")
public class AlbumController {

    private final AlbumService albumService;
    private final WebMapper webMapper;

    public AlbumController(AlbumService albumService, WebMapper webMapper) {
        this.albumService = albumService;
        this.webMapper = webMapper;
    }

    @GetMapping
    public String listAlbums(@RequestParam(defaultValue = "0") int page,
                             Authentication auth,
                             Model model) {
        Page<Album> albumsPage = albumService.getUserAlbums(auth.getName(), PageRequest.of(Math.max(0, page), 12));
        Page<AlbumSummaryDTO> summaries = albumsPage.map(a -> webMapper.toAlbumSummary(a, a.getPhotos().size()));
        model.addAttribute("albums", summaries);
        return "albums/list";
    }

    @PostMapping
    public String createAlbum(@RequestParam String name,
                              @RequestParam(required = false) String description,
                              Authentication auth,
                              RedirectAttributes redirectAttributes) {
        try {
            Album created = albumService.createAlbum(name, description, auth.getName());
            redirectAttributes.addFlashAttribute("message", "Album créé.");
            return "redirect:/albums/" + created.getId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/albums";
        }
    }

    @GetMapping("/{id}")
    public String albumDetail(@PathVariable Long id, Model model) {
        Album album = albumService.getAlbumDetails(id);
        AlbumDetailDTO detail = webMapper.toAlbumDetail(album);
        model.addAttribute("album", detail);
        return "albums/detail";
    }

    @PostMapping("/{id}/photos")
    public String addPhoto(@PathVariable Long id,
                           @RequestParam Long photoId,
                           RedirectAttributes redirectAttributes) {
        albumService.addPhotoToAlbum(id, photoId);
        redirectAttributes.addFlashAttribute("message", "Photo ajoutée à l'album.");
        return "redirect:/albums/" + id;
    }

    @PostMapping("/{id}/photos/{photoId}/delete")
    public String removePhoto(@PathVariable Long id,
                              @PathVariable Long photoId,
                              RedirectAttributes redirectAttributes) {
        albumService.removePhotoFromAlbum(id, photoId);
        redirectAttributes.addFlashAttribute("message", "Photo retirée de l'album.");
        return "redirect:/albums/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteAlbum(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        albumService.deleteAlbum(id);
        redirectAttributes.addFlashAttribute("message", "Album supprimé.");
        return "redirect:/albums";
    }

    @PostMapping("/add-photo")
    public String addPhotoFromSelection(@RequestParam Long albumId,
                                        @RequestParam Long photoId,
                                        RedirectAttributes redirectAttributes) {
        albumService.addPhotoToAlbum(albumId, photoId);
        redirectAttributes.addFlashAttribute("message", "Photo ajoutée à l'album.");
        return "redirect:/albums/" + albumId;
    }
}