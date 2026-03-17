# 웹툰 회차 구매 API

## 실행 방법

```bash
./gradlew bootRun
```

H2 인메모리 DB를 사용하므로 별도 DB 설치 없이 바로 실행 가능합니다.
실행 후 `http://localhost:8080/h2-console`에서 DB 확인 가능 (JDBC URL: `jdbc:h2:mem:comics`)

테스트 실행:
```bash
./gradlew test
```

---

## 1. API 설계

### 1-1. 회차 구매

- **Endpoint**: `POST /users/{userId}/episodes/{episodeId}/purchase`
- **설명**: 사용자가 코인으로 회차를 구매하고, 열람 권한을 부여합니다.

**Request**
- Path Variable
  - `userId` (Long): 사용자 ID
  - `episodeId` (Long): 회차 ID

**Response (200 OK)**
```json
{
  "purchaseId": 1,
  "userId": 1,
  "episodeId": 1,
  "price": 3,
  "purchasedAt": "2026-03-17T14:30:00"
}
```

**에러 코드**

| 상태 코드 | 에러 코드 | 설명 |
|----------|----------|------|
| 404 | USER_NOT_FOUND | 유저가 존재하지 않음 |
| 404 | EPISODE_NOT_FOUND | 회차가 존재하지 않음 |
| 400 | EPISODE_IS_FREE | 무료 회차에 대한 구매 요청 |
| 400 | INSUFFICIENT_COIN | 코인 잔액 부족 |
| 409 | ALREADY_PURCHASED | 이미 구매한 회차 |

**테스트**
```bash
# 정상 구매
curl -X POST http://localhost:8080/users/1/episodes/1/purchase

# 중복 구매 시도 -> 409
curl -X POST http://localhost:8080/users/1/episodes/1/purchase

# 코인 부족 -> 400
curl -X POST http://localhost:8080/users/3/episodes/1/purchase
```

### 1-2. 회차 열람

- **Endpoint**: `GET /users/{userId}/episodes/{episodeId}/access`
- **설명**: 구매한 회차 또는 무료 회차를 열람합니다.

**Request**
- Path Variable
  - `userId` (Long): 사용자 ID
  - `episodeId` (Long): 회차 ID

**Response (200 OK)**
```json
{
  "episodeId": 1,
  "title": "1화 - 시작",
  "comicId": 1
}
```

**에러 코드**

| 상태 코드 | 에러 코드 | 설명 |
|----------|----------|------|
| 404 | USER_NOT_FOUND | 유저가 존재하지 않음 |
| 404 | EPISODE_NOT_FOUND | 회차가 존재하지 않음 |
| 403 | ACCESS_DENIED | 구매하지 않은 유료 회차 |

**테스트**
```bash
# 구매한 회차 열람
curl http://localhost:8080/users/1/episodes/1/access

# 무료 회차 열람 (구매 없이 가능)
curl http://localhost:8080/users/1/episodes/4/access

# 미구매 유료 회차 -> 403
curl http://localhost:8080/users/2/episodes/1/access
```

---

## 2. 데이터베이스 설계

테이블 4개로 구성했습니다.

### DDL

```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL,
    coin INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE episodes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    comic_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    price INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE purchases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    episode_id BIGINT NOT NULL,
    price INT NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT uk_purchase UNIQUE (user_id, episode_id),
    CONSTRAINT fk_purchase_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_purchase_episode FOREIGN KEY (episode_id) REFERENCES episodes(id)
);

CREATE TABLE user_episode_access (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    episode_id BIGINT NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT uk_access UNIQUE (user_id, episode_id),
    CONSTRAINT fk_access_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_access_episode FOREIGN KEY (episode_id) REFERENCES episodes(id)
);
```

### 설계 포인트

- **purchases.price**: 구매 시점의 가격을 별도로 저장합니다. 회차 가격이 변경되더라도 결제 이력을 정확하게 유지하기 위해서입니다.
- **UNIQUE(user_id, episode_id)**: purchases와 user_episode_access 모두에 유니크 제약조건을 걸어 중복을 방지합니다.
- **Episode에 isFree 컬럼을 두지 않은 이유**: `price == 0`이면 무료입니다. boolean 컬럼을 따로 두면 price와 상태가 불일치할 수 있습니다.
- **Purchase와 UserEpisodeAccess 분리**: 지금은 "구매 = 열람 권한"이지만, 이벤트 무료 열람이나 프로모션 등 구매 없이 열람이 부여되는 케이스를 고려하면 분리하는 게 확장성이 좋습니다.

---

## 3. 중복 결제 방지 전략

### 선택한 방식

**DB Unique Key**를 선택했습니다.

### 동작 방식

1. 서비스 레이어에서 `existsByUserIdAndEpisodeId`로 이미 구매했는지 체크 (일반적인 케이스 처리)
2. `UPDATE ... WHERE coin >= price` 쿼리로 코인 차감 + 잔액 체크를 한번에 처리
3. Purchase 테이블의 `UNIQUE(user_id, episode_id)` 제약조건이 DB 레벨에서 중복 INSERT를 방지 (동시 요청 처리)
4. `DataIntegrityViolationException` 발생 시 GlobalExceptionHandler에서 제약조건 이름을 확인하고 적절한 에러 응답 반환
5. 전체 로직이 `@Transactional`로 감싸져 있어, 중간에 실패하면 전부 롤백

### 동시 요청 시나리오

**같은 유저 + 같은 회차를 동시에 구매하는 경우:**
- 두 요청 모두 `existsBy...` 체크를 통과할 수 있음
- 하지만 `GenerationType.IDENTITY`를 사용하므로 `save()` 시점에 즉시 INSERT가 실행됨
- 먼저 INSERT된 요청이 성공하고, 나중 요청은 UNIQUE 제약조건 위반으로 실패
- 실패한 트랜잭션은 롤백되어 코인 차감도 원복됨

**같은 유저 + 다른 회차를 동시에 구매하는 경우:**
- 코인 차감을 `UPDATE users SET coin = coin - :price WHERE id = :id AND coin >= :price` 쿼리로 처리
- DB의 UPDATE는 행 단위로 순차 처리되므로, 두 요청이 동시에 들어와도 코인이 이중 차감되지 않음
- 잔액이 부족하면 WHERE 조건에 걸려서 UPDATE가 0건 → INSUFFICIENT_COIN 에러 반환

### 핵심 코드

```java
// UserRepository - 코인 차감 (잔액 부족 시 0 반환)
@Modifying(clearAutomatically = true)
@Query("UPDATE User u SET u.coin = u.coin - :price WHERE u.id = :id AND u.coin >= :price")
int deductCoin(@Param("id") Long id, @Param("price") int price);

// PurchaseService - 구매 로직
@Transactional
public PurchaseResponse purchaseEpisode(Long userId, Long episodeId) {
    // ... 유저/회차 존재 확인, 중복 구매 체크 생략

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
```

### 왜 DB Unique Key인지

| 방식 | 장점 | 단점 |
|------|------|------|
| **DB Unique Key** | 구현 간단, 추가 인프라 불필요, DB가 보장 | 동시 요청 시 하나는 예외로 처리됨 |
| Redis 분산 락 | 빠른 선점 가능 | Redis 장애 시 정합성 깨짐, 인프라 추가 필요 |
| Lock (SELECT FOR UPDATE) | 동시성 제어 확실 | 데드락 가능성, 성능 저하 |

DB Unique Key를 선택한 이유:
- 결제에서 가장 중요한 건 **"중복이 절대 안 되는 것"**이고, DB 제약조건이 이걸 가장 확실하게 보장합니다.
- Redis는 장애 시 락이 풀릴 수 있어서, 어차피 DB 레벨 방어가 필요합니다. 그러면 처음부터 DB에서 해결하는 게 깔끔합니다.
- Lock은 데드락 관리가 필요하고, 이 규모에서는 UNIQUE 제약조건으로 충분합니다.
- 코인 잔액 정합성은 `UPDATE ... WHERE coin >= price` 쿼리로 DB 레벨에서 보장합니다.

---

## 4. AI 사용 관련

### 사용한 AI 도구

- Claude (Anthropic)

### 최초 프롬프트

> 웹툰 회차 구매 API를 설계해야 하는데, 동시성 문제랑 중복 결제 방지를 어떻게 처리할지 구조를 잡아줘. Spring Boot + JPA 기반이고, 테이블은 User, Episode, Purchase, UserEpisodeAccess 4개로 제한.

### AI 결과에 대한 본인 리뷰

**유용했던 부분**
- 기본적인 엔티티 구조와 JPA 어노테이션 설정은 정확했습니다. UNIQUE 제약조건 설정이나 `@Transactional`을 활용한 원자성 보장 등 기본 틀을 잡는 데 도움이 됐습니다.
- API 엔드포인트 설계와 에러 코드 분류도 참고할 만했습니다.

**부적절하거나 수정한 부분**
- 엔티티에서 `@Setter`를 써서 Service에서 `new` + setter로 객체를 만드는 방식이었습니다. 도메인 객체가 자기 생성 로직을 가지고 있는 게 맞다고 생각해서 정적 팩토리 메서드(`createPurchase`, `createAccess`)로 바꿨습니다.
- 폴더 구조가 `entity/repository/service/controller`로 단순하게 나뉘어 있었는데, 평소 작업하던 프로젝트 구조(`domain/{도메인명}/domain,service,controller,dto,repository`)에 맞춰서 재구성했습니다.
- 에러 처리를 `ResponseStatusException`이랑 커스텀 예외를 섞어서 쓰고 있었는데, `ErrorCode` enum + `CustomException`으로 통일했습니다. 에러 응답 포맷이 일관되지 않으면 프론트 쪽에서 처리하기 불편하기 때문입니다.
- 동시 요청 시 UNIQUE 제약조건 위반에 대한 처리가 없었는데, `GlobalExceptionHandler`에서 `DataIntegrityViolationException`을 잡아서 에러 응답을 내려주도록 추가했습니다.

**본인이 기여한 내용**
- 전체 프로젝트 구조 설계 (도메인 기반 패키지 구조)
- 도메인 객체의 생성 패턴 결정 (정적 팩토리 메서드 + Builder)
- 에러 처리 체계 통일 (ErrorCode enum 기반)
- `BaseTimeEntity`를 활용한 공통 시간 필드 관리
- 동시성 안전장치 추가 (`DataIntegrityViolationException` 핸들링)
