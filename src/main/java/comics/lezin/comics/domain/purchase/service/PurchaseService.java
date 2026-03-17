package comics.lezin.comics.domain.purchase.service;

import comics.lezin.comics.domain.episode.domain.Episode;
import comics.lezin.comics.domain.episode.repository.EpisodeRepository;
import comics.lezin.comics.domain.purchase.domain.Purchase;
import comics.lezin.comics.domain.purchase.domain.UserEpisodeAccess;
import comics.lezin.comics.domain.purchase.dto.response.EpisodeAccessResponse;
import comics.lezin.comics.domain.purchase.dto.response.PurchaseResponse;
import comics.lezin.comics.domain.purchase.repository.PurchaseRepository;
import comics.lezin.comics.domain.purchase.repository.UserEpisodeAccessRepository;
import comics.lezin.comics.domain.user.repository.UserRepository;
import comics.lezin.comics.global.exception.CustomException;
import comics.lezin.comics.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PurchaseService {

	private final UserRepository userRepository;
	private final EpisodeRepository episodeRepository;
	private final PurchaseRepository purchaseRepository;
	private final UserEpisodeAccessRepository accessRepository;

	public PurchaseResponse purchaseEpisode(Long userId, Long episodeId) {
		if (!userRepository.existsById(userId)) {
			throw new CustomException(ErrorCode.USER_NOT_FOUND);
		}

		Episode episode = episodeRepository.findById(episodeId)
			.orElseThrow(() -> new CustomException(ErrorCode.EPISODE_NOT_FOUND));

		if (episode.isFree()) {
			throw new CustomException(ErrorCode.EPISODE_IS_FREE);
		}

		if (purchaseRepository.existsByUserIdAndEpisodeId(userId, episodeId)) {
			throw new CustomException(ErrorCode.ALREADY_PURCHASED);
		}

		// 코인 차감 (UPDATE WHERE coin >= price 로 잔액 부족 체크 + 차감을 한번에 처리)
		int updated = userRepository.deductCoin(userId, episode.getPrice());
		if (updated == 0) {
			throw new CustomException(ErrorCode.INSUFFICIENT_COIN);
		}

		Purchase purchase = Purchase.createPurchase(userId, episodeId, episode.getPrice());
		purchaseRepository.save(purchase);

		UserEpisodeAccess access = UserEpisodeAccess.createAccess(userId, episodeId);
		accessRepository.save(access);

		return PurchaseResponse.from(purchase);
	}

	@Transactional(readOnly = true)
	public EpisodeAccessResponse getEpisodeAccess(Long userId, Long episodeId) {
		if (!userRepository.existsById(userId)) {
			throw new CustomException(ErrorCode.USER_NOT_FOUND);
		}

		Episode episode = episodeRepository.findById(episodeId)
			.orElseThrow(() -> new CustomException(ErrorCode.EPISODE_NOT_FOUND));

		boolean hasAccess = episode.isFree()
			|| accessRepository.existsByUserIdAndEpisodeId(userId, episodeId);

		if (!hasAccess) {
			throw new CustomException(ErrorCode.ACCESS_DENIED);
		}

		return EpisodeAccessResponse.from(episode);
	}
}
