package comics.lezin.comics.domain.purchase.service;

import comics.lezin.comics.domain.episode.domain.Episode;
import comics.lezin.comics.domain.episode.repository.EpisodeRepository;
import comics.lezin.comics.domain.purchase.dto.response.EpisodeAccessResponse;
import comics.lezin.comics.domain.purchase.dto.response.PurchaseResponse;
import comics.lezin.comics.domain.purchase.repository.PurchaseRepository;
import comics.lezin.comics.domain.purchase.repository.UserEpisodeAccessRepository;
import comics.lezin.comics.domain.user.domain.User;
import comics.lezin.comics.domain.user.repository.UserRepository;
import comics.lezin.comics.global.exception.CustomException;
import comics.lezin.comics.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class PurchaseServiceTest {

	@Autowired
	private PurchaseService purchaseService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EpisodeRepository episodeRepository;

	@Autowired
	private PurchaseRepository purchaseRepository;

	@Autowired
	private UserEpisodeAccessRepository accessRepository;

	private User user;
	private Episode paidEpisode;
	private Episode freeEpisode;

	@BeforeEach
	void setUp() {
		accessRepository.deleteAll();
		purchaseRepository.deleteAll();
		episodeRepository.deleteAll();
		userRepository.deleteAll();

		user = userRepository.save(User.createUser("testuser", 100));
		paidEpisode = episodeRepository.save(Episode.createEpisode(1L, "1화 - 시작", 3));
		freeEpisode = episodeRepository.save(Episode.createEpisode(1L, "프롤로그", 0));
	}

	@Test
	@DisplayName("회차 정상 구매")
	void purchaseEpisode_success() {
		// when
		PurchaseResponse response = purchaseService.purchaseEpisode(user.getId(), paidEpisode.getId());

		// then
		assertThat(response.purchaseId()).isNotNull();
		assertThat(response.userId()).isEqualTo(user.getId());
		assertThat(response.episodeId()).isEqualTo(paidEpisode.getId());
		assertThat(response.price()).isEqualTo(3);

		User updatedUser = userRepository.findById(user.getId()).orElseThrow();
		assertThat(updatedUser.getCoin()).isEqualTo(97);
		assertThat(accessRepository.existsByUserIdAndEpisodeId(user.getId(), paidEpisode.getId())).isTrue();
	}

	@Test
	@DisplayName("중복 구매 시 ALREADY_PURCHASED")
	void purchaseEpisode_duplicate() {
		// given
		purchaseService.purchaseEpisode(user.getId(), paidEpisode.getId());

		// when & then
		assertThatThrownBy(() -> purchaseService.purchaseEpisode(user.getId(), paidEpisode.getId()))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.ALREADY_PURCHASED));
	}

	@Test
	@DisplayName("코인 부족 시 INSUFFICIENT_COIN")
	void purchaseEpisode_insufficientCoin() {
		// given
		User poorUser = userRepository.save(User.createUser("poor", 0));

		// when & then
		assertThatThrownBy(() -> purchaseService.purchaseEpisode(poorUser.getId(), paidEpisode.getId()))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_COIN));
	}

	@Test
	@DisplayName("무료 회차 구매 시도 시 EPISODE_IS_FREE")
	void purchaseEpisode_freeEpisode() {
		// when & then
		assertThatThrownBy(() -> purchaseService.purchaseEpisode(user.getId(), freeEpisode.getId()))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.EPISODE_IS_FREE));
	}

	@Test
	@DisplayName("존재하지 않는 유저 구매 시 USER_NOT_FOUND")
	void purchaseEpisode_userNotFound() {
		// when & then
		assertThatThrownBy(() -> purchaseService.purchaseEpisode(9999L, paidEpisode.getId()))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
	}

	@Test
	@DisplayName("존재하지 않는 회차 구매 시 EPISODE_NOT_FOUND")
	void purchaseEpisode_episodeNotFound() {
		// when & then
		assertThatThrownBy(() -> purchaseService.purchaseEpisode(user.getId(), 9999L))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.EPISODE_NOT_FOUND));
	}

	@Test
	@DisplayName("구매한 회차 열람")
	void getEpisodeAccess_purchased() {
		// given
		purchaseService.purchaseEpisode(user.getId(), paidEpisode.getId());

		// when
		EpisodeAccessResponse response = purchaseService.getEpisodeAccess(user.getId(), paidEpisode.getId());

		// then
		assertThat(response.episodeId()).isEqualTo(paidEpisode.getId());
		assertThat(response.title()).isEqualTo("1화 - 시작");
		assertThat(response.comicId()).isEqualTo(1L);
	}

	@Test
	@DisplayName("무료 회차는 구매 없이 열람 가능")
	void getEpisodeAccess_free() {
		// when
		EpisodeAccessResponse response = purchaseService.getEpisodeAccess(user.getId(), freeEpisode.getId());

		// then
		assertThat(response.episodeId()).isEqualTo(freeEpisode.getId());
		assertThat(response.title()).isEqualTo("프롤로그");
	}

	@Test
	@DisplayName("미구매 유료 회차 열람 시 ACCESS_DENIED")
	void getEpisodeAccess_denied() {
		// when & then
		assertThatThrownBy(() -> purchaseService.getEpisodeAccess(user.getId(), paidEpisode.getId()))
			.isInstanceOf(CustomException.class)
			.satisfies(ex -> assertThat(((CustomException) ex).getErrorCode()).isEqualTo(ErrorCode.ACCESS_DENIED));
	}
}
