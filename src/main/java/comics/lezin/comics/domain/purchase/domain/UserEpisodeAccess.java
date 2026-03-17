package comics.lezin.comics.domain.purchase.domain;

import comics.lezin.comics.domain.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_episode_access", uniqueConstraints = {
	@UniqueConstraint(name = "uk_access_user_episode", columnNames = {"user_id", "episode_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEpisodeAccess extends BaseTimeEntity {

	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "episode_id", nullable = false)
	private Long episodeId;

	@Builder(access = AccessLevel.PRIVATE)
	public UserEpisodeAccess(Long userId, Long episodeId) {
		this.userId = userId;
		this.episodeId = episodeId;
	}

	public static UserEpisodeAccess createAccess(Long userId, Long episodeId) {
		return UserEpisodeAccess.builder()
			.userId(userId)
			.episodeId(episodeId)
			.build();
	}
}
