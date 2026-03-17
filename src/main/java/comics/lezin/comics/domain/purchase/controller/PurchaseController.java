package comics.lezin.comics.domain.purchase.controller;

import comics.lezin.comics.domain.purchase.dto.response.EpisodeAccessResponse;
import comics.lezin.comics.domain.purchase.dto.response.PurchaseResponse;
import comics.lezin.comics.domain.purchase.service.PurchaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/episodes/{episodeId}")
@RequiredArgsConstructor
public class PurchaseController {

	private final PurchaseService purchaseService;

	@PostMapping("/purchase")
	public PurchaseResponse purchase(@PathVariable Long userId, @PathVariable Long episodeId) {
		return purchaseService.purchaseEpisode(userId, episodeId);
	}

	@GetMapping("/access")
	public EpisodeAccessResponse access(@PathVariable Long userId, @PathVariable Long episodeId) {
		return purchaseService.getEpisodeAccess(userId, episodeId);
	}
}
