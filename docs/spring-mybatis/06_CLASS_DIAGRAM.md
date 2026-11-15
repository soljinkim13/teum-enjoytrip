# 06. 실제 구현 클래스 다이어그램

아래 UML은 이번 작업본의 핵심 구조를 반영합니다. `SpringConfig`의 `@Bean` 생성, Repository 인터페이스, MyBatis Mapper와 XML 연결을 기준으로 작성했습니다.

```mermaid
classDiagram
  class PlaceController {+regions() ResponseEntity~String~;+search(req) ResponseEntity~String~;+detail(id) ResponseEntity~String~}
  class AuthController {+session(req);+register(req);+login(req);+logout(req);+resetRequest(req);+resetConfirm(req)}
  class UserController {+me(req);+update(req);+password(req);+delete(req);+preferences(req)}
  class TripController {+list(req);+create(req);+detail(id,req);+update(id,req);+delete(id,req)}
  class PlaceService {+regions();+subregions(sido);+search(query);+detail(id)}
  class UserService {+register();+login();+get();+update();+delete()}
  class TripService {+create();+list();+get();+update();+delete()}
  class PreferenceService {+get();+save();+delete()}
  class PasswordResetService {+request(email);+confirm(token,password)}
  class AccountService {+deleteAccount(user,password)}
  class PasswordResetFacade {+confirm(token,password)}
  class PlaceRepository {<<interface>>;+regions(sido);+search(...);+detail(id)}
  class UserRepository {<<interface>>;+byId(id);+byEmail(email);+insert(user);+update(user);+delete(id)}
  class TripRepository {<<interface>>;+listByOwner(id);+byOwnerAndId(id,trip);+insert(trip);+update(trip);+delete(...)}
  class PreferenceRepository {<<interface>>;+get(owner);+save(owner,p);+delete(owner)}
  class ResetTokenRepository {<<interface>>;+put(hash,user,expires);+consume(hash,time)}
  class MyBatisPlaceRepository
  class MyBatisUserRepository
  class MyBatisTripRepository
  class MyBatisPreferenceRepository
  class MyBatisResetTokenRepository
  class PlaceMapper {<<Mapper>>}
  class UserMapper {<<Mapper>>}
  class TripMapper {<<Mapper>>}
  class PreferenceMapper {<<Mapper>>}
  class ResetTokenMapper {<<Mapper>>}
  PlaceController --> PlaceService
  AuthController --> UserService
  AuthController --> PasswordResetService
  AuthController --> PasswordResetFacade
  UserController --> UserService
  UserController --> PreferenceService
  UserController --> AccountService
  TripController --> TripService
  AccountService --> TripService
  AccountService --> UserService
  AccountService --> PreferenceService
  PasswordResetFacade --> PasswordResetService
  PlaceService --> PlaceRepository
  UserService --> UserRepository
  TripService --> TripRepository
  PreferenceService --> PreferenceRepository
  PasswordResetService --> ResetTokenRepository
  PasswordResetService --> UserRepository
  MyBatisPlaceRepository ..|> PlaceRepository
  MyBatisUserRepository ..|> UserRepository
  MyBatisTripRepository ..|> TripRepository
  MyBatisPreferenceRepository ..|> PreferenceRepository
  MyBatisResetTokenRepository ..|> ResetTokenRepository
  MyBatisPlaceRepository --> PlaceMapper
  MyBatisUserRepository --> UserMapper
  MyBatisTripRepository --> TripMapper
  MyBatisPreferenceRepository --> PreferenceMapper
  MyBatisResetTokenRepository --> ResetTokenMapper
```

고해상도 별도 제출 그림: `SpringMyBatis_Class_Diagram.svg`, `SpringMyBatis_Class_Diagram.png`. 각각 Graphviz로 그린 관계 중심 요약본이며 클래스 메서드의 상세 목록은 위 Mermaid와 실제 Java 소스를 우선합니다.
