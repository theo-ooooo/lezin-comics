package comics.lezin.comics.domain.episode.domain;

import comics.lezin.comics.domain.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "episodes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Episode extends BaseTimeEntity {

	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "comic_id", nullable = false)
	private Long comicId;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private int price;

	@Builder(access = AccessLevel.PRIVATE)
	public Episode(Long comicId, String title, int price) {
		this.comicId = comicId;
		this.title = title;
		this.price = price;
	}

	public static Episode createEpisode(Long comicId, String title, int price) {
		return Episode.builder()
			.comicId(comicId)
			.title(title)
			.price(price)
			.build();
	}

	public boolean isFree() {
		return this.price == 0;
	}
}
