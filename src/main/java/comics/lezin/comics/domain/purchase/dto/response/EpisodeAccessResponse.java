package comics.lezin.comics.domain.purchase.dto.response;

import comics.lezin.comics.domain.episode.domain.Episode;

public record EpisodeAccessResponse(Long episodeId, String title, Long comicId) {

	public static EpisodeAccessResponse from(Episode episode) {
		return new EpisodeAccessResponse(
			episode.getId(),
			episode.getTitle(),
			episode.getComicId()
		);
	}
}
