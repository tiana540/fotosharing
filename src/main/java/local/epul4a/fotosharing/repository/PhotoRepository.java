package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.Photo;
import local.epul4a.fotosharing.domain.Visibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    @EntityGraph(attributePaths = {"owner"})
    Optional<Photo> findWithOwnerById(Long id);

    @EntityGraph(attributePaths = {"owner"})
    Page<Photo> findByOwnerIdOrderByCreatedAtDesc(Long ownerId, Pageable pageable);

    @EntityGraph(attributePaths = {"owner"})
    Page<Photo> findByVisibilityOrderByCreatedAtDesc(Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = {"owner"})
    @Query("SELECT p FROM Photo p JOIN p.partages s WHERE s.user.id = :userId ORDER BY p.createdAt DESC")
    Page<Photo> findSharedWithUser(@Param("userId") Long userId, Pageable pageable);

    List<Photo> findAllByOwnerId(Long ownerId);
}