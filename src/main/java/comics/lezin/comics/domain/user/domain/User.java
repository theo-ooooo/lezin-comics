package comics.lezin.comics.domain.user.domain;

import comics.lezin.comics.domain.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String username;

	@Column(nullable = false)
	private int coin;

	@Builder(access = AccessLevel.PRIVATE)
	public User(String username, int coin) {
		this.username = username;
		this.coin = coin;
	}

	public static User createUser(String username, int coin) {
		return User.builder()
			.username(username)
			.coin(coin)
			.build();
	}

}
