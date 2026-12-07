package local.epul4a.fotosharing.web.controller;

import local.epul4a.fotosharing.domain.*;
import local.epul4a.fotosharing.repository.AlbumRepository;
import local.epul4a.fotosharing.repository.CommentaireRepository;
import local.epul4a.fotosharing.service.AlbumService;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.SecurityService;
import local.epul4a.fotosharing.service.SharingService;
import local.epul4a.fotosharing.web.dto.AlbumSummaryDTO;
import local.epul4a.fotosharing.web.dto.PhotoCardDTO;
import local.epul4a.fotosharing.web.dto.PhotoDetailDTO;
import local.epul4a.fotosharing.web.mapper.WebMapper;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/photos")
public class PhotoController {

    private final PhotoService photoService;
    private final SharingService sharingService;
    private final SecurityService securityService;
    private final AlbumService albumService;
    private final CommentaireRepository commentaireRepository;
    private final AlbumRepository albumRepository;
    private final WebMapper webMapper;

    public PhotoController(PhotoService photoService,
                           SharingService sharingService,
                           SecurityService securityService,
                           CommentaireRepository commentaireRepository,
                           AlbumRepository albumRepository,
                           WebMapper webMapper,
                           AlbumService albumService) {
        this.photoService = photoService;
        this.sharingService = sharingService;
        this.securityService = securityService;
        this.commentaireRepository = commentaireRepository;
        this.albumRepository = albumRepository;
        this.webMapper = webMapper;
        this.albumService = albumService;
    }

    @GetMapping
    public String listPhotos(@RequestParam(required = false) String tab,
                             @RequestParam(required = false) String keyword,
                             @RequestParam(required = false) Long albumId,
                             @RequestParam(defaultValue = "0") int page,
                             Authentication auth,
                             Model model) {

        boolean isAuthenticated = (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser"));

        // Redirection immédiate vers le login si un anonyme essaie d'accéder à un onglet privé
        if (!isAuthenticated && ("mine".equals(tab) || "shared".equals(tab))) {
            return "redirect:/login";
        }

        // Si aucun onglet n'est spécifié :
        if (tab == null) {
            tab = isAuthenticated ? "mine" : "public";
        }

        Pageable pageable = PageRequest.of(Math.max(0, page), 12);
        String username = isAuthenticated ? auth.getName() : null;


        Page<Photo> photoPage = photoService.searchPhotos(keyword, albumId, tab, username, pageable);

        Page<PhotoCardDTO> cards = photoPage.map(webMapper::toPhotoCard);
        List<AlbumSummaryDTO> userAlbums = isAuthenticated
                ? albumService.getUserAlbums(auth.getName(), PageRequest.of(0, 100))
                .stream()
                .map(a -> webMapper.toAlbumSummary(a, a.getPhotos().size()))
                .toList()
                : List.of();
        model.addAttribute("photos", cards);
        model.addAttribute("currentTab", tab);
        model.addAttribute("keyword", keyword);
        model.addAttribute("albumId", albumId);
        model.addAttribute("userAlbums", userAlbums);
        return "photos/list";
    }

    @GetMapping("/upload")
    public String uploadForm(Model model) {
        model.addAttribute("visibilities", Visibility.values());
        return "photos/upload";
    }

    @PostMapping("/upload")
    public String handleUpload(@RequestParam("file") MultipartFile file,
                               @RequestParam("title") String title,
                               @RequestParam(value = "description", required = false) String description,
                               @RequestParam(value = "visibility", defaultValue = "PRIVATE") Visibility visibility,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        Photo saved = photoService.uploadPhoto(file, title, description, visibility, auth.getName());
        redirectAttributes.addFlashAttribute("message", "Photo téléversée avec succès.");
        return "redirect:/photos/" + saved.getId();
    }

    @GetMapping("/{id}")
    public String photoDetail(@PathVariable Long id, Authentication auth, Model model) {
        Photo photo = photoService.getPhotoDetails(id);

        // Vérification de l'authentification
        boolean isAuthenticated = (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser"));

        if (photo.getVisibility() != Visibility.PUBLIC) {
            if (!isAuthenticated) {
                // Utilisateur non connecté essayant d'accéder à une photo privée -> Redirection vers le login
                return "redirect:/login";
            }
            // Si connecté mais sans droits, securityService lèvera l'accès refusé (qui gérera le 404)
            if (!securityService.canViewPhoto(auth, id)) {
                throw new org.springframework.security.access.AccessDeniedException("Accès refusé");
            }
        }

        List<Commentaire> comments = commentaireRepository
                .findByPhotoIdOrderByCreatedAtDesc(id, PageRequest.of(0, 100))
                .getContent();

        // Sécurisation de l'appel pour les utilisateurs non connectés
        List<Partage> shares = (isAuthenticated && securityService.canManageShares(auth, id))
                ? sharingService.listSharesForPhoto(id)
                : List.of();

        PhotoDetailDTO detail = webMapper.toPhotoDetail(photo, comments, shares, auth);

        // Albums de l'utilisateur courant uniquement s'il est connecté
        List<AlbumSummaryDTO> userAlbums = isAuthenticated
                ? albumService.getUserAlbums(auth.getName(), PageRequest.of(0, 50))
                .stream()
                .map(a -> webMapper.toAlbumSummary(a, a.getPhotos().size()))
                .toList()
                : List.of();

        model.addAttribute("photo", detail);
        model.addAttribute("permissionLevels", PermissionLevel.values());
        model.addAttribute("visibilities", Visibility.values());
        model.addAttribute("userAlbums", userAlbums);
        return "photos/detail";
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> servePhotoFile(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "false") boolean thumb,Authentication auth) {
        Photo photo = photoService.getPhotoDetails(id);

        // Vérification de sécurité pour le fichier
        boolean isAuthenticated = (auth != null && auth.isAuthenticated() && !auth.getName().equals("anonymousUser"));
        if (photo.getVisibility() != Visibility.PUBLIC) {
            if (!isAuthenticated || !securityService.canViewPhoto(auth, id)) {
                throw new org.springframework.security.access.AccessDeniedException("Accès refusé");
            }
        }
        PhotoService.BinaryFile binary = photoService.loadPhotoBinary(id, thumb);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(binary.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .body(binary.resource());
    }

    @PostMapping("/{id}/edit")
    public String editPhoto(@PathVariable Long id,
                            @RequestParam String title,
                            @RequestParam(required = false) String description,
                            RedirectAttributes redirectAttributes) {
        photoService.updateMetadata(id, title, description);
        redirectAttributes.addFlashAttribute("message", "Informations de la photo mises à jour.");
        return "redirect:/photos/" + id;
    }

    @PostMapping("/{id}/visibility")
    public String changeVisibility(@PathVariable Long id,
                                   @RequestParam Visibility visibility,
                                   Authentication auth,
                                   RedirectAttributes redirectAttributes) {
        try {
            Photo photo = photoService.getPhotoDetails(id);
            boolean isOwner = photo.getOwner().getUsername().equals(auth.getName());

            photoService.changeVisibility(id, visibility, auth.getName());
            redirectAttributes.addFlashAttribute("message", "Visibilité modifiée.");

            if (!isOwner && visibility == Visibility.PRIVATE) {
                return "redirect:/photos?tab=public";
            }
            return "redirect:/photos/" + id;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/photos/" + id;
        }
    }

    @PostMapping("/{id}/delete")
    public String deletePhoto(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        photoService.deletePhoto(id);
        redirectAttributes.addFlashAttribute("message", "Photo supprimée définitivement.");
        return "redirect:/photos";
    }

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id,
                             @RequestParam String text,
                             Authentication auth,
                             RedirectAttributes redirectAttributes) {
        try {
            photoService.addComment(id, text, auth.getName());
            redirectAttributes.addFlashAttribute("message", "Commentaire ajouté.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/photos/" + id;
    }

    @PostMapping("/{photoId}/comments/{commentId}/delete")
    public String deleteComment(@PathVariable Long photoId,
                                @PathVariable Long commentId,
                                RedirectAttributes redirectAttributes) {
        photoService.deleteComment(commentId);
        redirectAttributes.addFlashAttribute("message", "Commentaire supprimé.");
        return "redirect:/photos/" + photoId;
    }

    @PostMapping("/{id}/shares")
    public String addOrUpdateShare(@PathVariable Long id,
                                   @RequestParam String targetUsername,
                                   @RequestParam PermissionLevel permissionLevel,
                                   RedirectAttributes redirectAttributes) {
        try {
            sharingService.sharePhoto(id, targetUsername, permissionLevel);
            redirectAttributes.addFlashAttribute("message", "Partage enregistré pour " + targetUsername + ".");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/photos/" + id;
    }

    @PostMapping("/{id}/shares/{userId}/delete")
    public String revokeShare(@PathVariable Long id,
                              @PathVariable Long userId,
                              RedirectAttributes redirectAttributes) {
        sharingService.revokeShare(id, userId);
        redirectAttributes.addFlashAttribute("message", "Accès révoqué.");
        return "redirect:/photos/" + id;
    }
}