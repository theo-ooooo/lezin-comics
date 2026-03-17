package comics.lezin.comics.domain.purchase.dto.response;

import comics.lezin.comics.domain.purchase.domain.Purchase;

import java.time.LocalDateTime;

public record PurchaseResponse(Long purchaseId, Long userId, Long episodeId, int price, LocalDateTime purchasedAt) {

	public static PurchaseResponse from(Purchase purchase) {
		return new PurchaseResponse(
			purchase.getId(),
			purchase.getUserId(),
			purchase.getEpisodeId(),
			purchase.getPrice(),
			purchase.getCreatedAt()
		);
	}
}
