package comics.lezin.comics.domain.user.repository;

import comics.lezin.comics.domain.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

	@Modifying(clearAutomatically = true)
	@Query("UPDATE User u SET u.coin = u.coin - :price WHERE u.id = :id AND u.coin >= :price")
	int deductCoin(@Param("id") Long id, @Param("price") int price);
}
