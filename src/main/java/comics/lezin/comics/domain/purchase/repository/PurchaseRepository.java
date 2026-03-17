package comics.lezin.comics.domain.purchase.repository;

import comics.lezin.comics.domain.purchase.domain.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

	boolean existsByUserIdAndEpisodeId(Long userId, Long episodeId);
}
