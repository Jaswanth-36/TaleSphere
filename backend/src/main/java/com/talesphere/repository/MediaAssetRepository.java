package com.talesphere.repository;

import com.talesphere.entity.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    List<MediaAsset> findTop100ByOrderByIdDesc();
}
