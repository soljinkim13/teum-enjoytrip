# 개선된 Class Diagram / DB ERD

```mermaid
classDiagram
  class ApiServlet {
    +service(req,res)
    +doGet(req,res)
    +doPost(req,res)
    +doDelete(req,res)
  }
  class UserService {
    +register(email,password,nickname)
    +login(email,password)
    +update(id,email,nickname)
    +changePassword(id,current,next)
    +delete(id,current)
  }
  class TripService {
    +create(owner,body)
    +get(owner,id)
    +list(owner)
    +update(owner,id,body)
    +delete(owner,id)
  }
  class UserRepository {
    <<interface>>
    +byId(id)
    +byEmail(email)
    +insert(user)
    +update(user)
    +delete(id)
  }
  class TripRepository {
    <<interface>>
    +listByOwner(owner)
    +byOwnerAndId(owner,id)
    +insert(trip)
    +update(trip)
    +delete(owner,id)
  }
  class MemoryUserRepository
  class JdbcUserRepository
  class MemoryTripRepository
  class JdbcTripRepository
  ApiServlet --> UserService
  ApiServlet --> TripService
  UserService --> UserRepository
  TripService --> TripRepository
  UserRepository <|.. MemoryUserRepository
  UserRepository <|.. JdbcUserRepository
  TripRepository <|.. MemoryTripRepository
  TripRepository <|.. JdbcTripRepository
```

```mermaid
erDiagram
  USERS ||--o{ TRIPS : owns
  TRIPS ||--o{ TRIP_STOPS : contains
  USERS {
    char_36 id PK
    varchar email UK
    varchar password_hash
    varchar nickname
    varchar status
  }
  TRIPS {
    char_36 id PK
    char_36 user_id FK
    json planner_input
    json plan_snapshot
    int schema_version
  }
  TRIP_STOPS {
    char_36 id PK
    char_36 trip_id FK
    int day_number
    int visit_order
    varchar place_external_id
    varchar place_title
    double latitude
    double longitude
  }
```

향후 `user_preferences(user_id PK/FK, preference_json, version, updated_at)`를 별도 테이블로 확장할 수 있음. 지금은 온보딩 브라우저 저장 방식을 유지하여 기존 UI 동작을 보존함.
