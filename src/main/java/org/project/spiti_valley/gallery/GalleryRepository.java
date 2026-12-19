package org.project.spiti_valley.gallery;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface GalleryRepository extends JpaRepository<GalleryPhoto,Long>{Page<GalleryPhoto> findByTripId(Long tripId,Pageable pageable);}
