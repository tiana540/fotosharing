package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.Commentaire;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    @EntityGraph(attributePaths = {"author"})
    Page<Commentaire> findByPhotoIdOrderByCreatedAtDesc(Long photoId, Pageable pageable);
}