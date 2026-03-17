package comics.lezin.comics.domain.purchase.repository;

import comics.lezin.comics.domain.purchase.domain.UserEpisodeAccess;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserEpisodeAccessRepository extends JpaRepository<UserEpisodeAccess, Long> {

	boolean existsByUserIdAndEpisodeId(Long userId, Long episodeId);
}
