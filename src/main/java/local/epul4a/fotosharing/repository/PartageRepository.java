package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.Partage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PartageRepository extends JpaRepository<Partage, Long> {

    Optional<Partage> findByPhotoIdAndUserId(Long photoId, Long userId);

    @EntityGraph(attributePaths = {"user"})
    List<Partage> findByPhotoIdOrderByCreatedAtDesc(Long photoId);

    void deleteByPhotoIdAndUserId(Long photoId, Long userId);
}