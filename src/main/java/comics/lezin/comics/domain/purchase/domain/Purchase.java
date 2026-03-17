package comics.lezin.comics.domain.purchase.domain;

import comics.lezin.comics.domain.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "purchases", uniqueConstraints = {
	@UniqueConstraint(name = "uk_purchase_user_episode", columnNames = {"user_id", "episode_id"})
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Purchase extends BaseTimeEntity {

	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "episode_id", nullable = false)
	private Long episodeId;

	@Column(nullable = false)
	private int price;

	@Builder(access = AccessLevel.PRIVATE)
	public Purchase(Long userId, Long episodeId, int price) {
		this.userId = userId;
		this.episodeId = episodeId;
		this.price = price;
	}

	public static Purchase createPurchase(Long userId, Long episodeId, int price) {
		return Purchase.builder()
			.userId(userId)
			.episodeId(episodeId)
			.price(price)
			.build();
	}
}
