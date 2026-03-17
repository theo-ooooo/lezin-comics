package comics.lezin.comics.domain.episode.repository;

import comics.lezin.comics.domain.episode.domain.Episode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EpisodeRepository extends JpaRepository<Episode, Long> {
}
