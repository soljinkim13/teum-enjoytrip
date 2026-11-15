# Migration patch manifest

Apply this overlay ZIP to a copy of the original `EnjoyTrip_DataBase-master` project directory.
The original input archive is not modified. The overlay contains only newly created and changed paths, excluding font files.

Changed existing files: **24** | New files: **40** | Unchanged source files: **183**

## Existing files changed

- `.env.example`
- `README.md`
- `docs/DATABASE.md`
- `docs/PROJECT_STRUCTURE.md`
- `docs/web-backend/01_REQUIREMENTS.md`
- `docs/web-backend/02_USECASE.md`
- `docs/web-backend/03_CLASS_DIAGRAM.md`
- `docs/web-backend/04_QA.md`
- `docs/web-backend/05_IMPLEMENTATION_DECISIONS.md`
- `scripts/build-war.py`
- `scripts/run-tomcat.mjs`
- `scripts/run-tomcat.ps1`
- `scripts/setup-keys.ps1`
- `web-backend/README.md`
- `web-backend/pom.xml`
- `web-backend/qa/README.md`
- `web-backend/qa/offline-http-test.sh`
- `web-backend/src/main/java/com/teum/controller/ApiServlet.java`
- `web-backend/src/main/java/com/teum/controller/PageServlet.java`
- `web-backend/src/main/java/com/teum/controller/RuntimeServlet.java`
- `web-backend/src/main/java/com/teum/repository/jdbc/JdbcPlaceRepository.java`
- `web-backend/src/main/java/com/teum/service/PlaceService.java`
- `web-backend/src/main/webapp/WEB-INF/web.xml`
- `web-backend/test-core.sh`

## Files added

- `docs/spring-mybatis/00_START_HERE.md`
- `docs/spring-mybatis/01_REQUIREMENTS_TRACEABILITY.md`
- `docs/spring-mybatis/02_CURRENT_TO_TARGET.md`
- `docs/spring-mybatis/03_API_MAPPER_SPEC.md`
- `docs/spring-mybatis/04_TEST_AND_HANDOFF.md`
- `docs/spring-mybatis/05_DECISIONS_AND_RISKS.md`
- `docs/spring-mybatis/06_CLASS_DIAGRAM.md`
- `docs/spring-mybatis/07_CHANGELOG.md`
- `docs/spring-mybatis/SpringMyBatis_Class_Diagram.dot`
- `docs/spring-mybatis/SpringMyBatis_Class_Diagram.png`
- `docs/spring-mybatis/SpringMyBatis_Class_Diagram.svg`
- `web-backend/qa/check-spring-mybatis-static.py`
- `web-backend/src/main/java/com/teum/mapper/PlaceMapper.java`
- `web-backend/src/main/java/com/teum/mapper/PreferenceMapper.java`
- `web-backend/src/main/java/com/teum/mapper/ResetTokenMapper.java`
- `web-backend/src/main/java/com/teum/mapper/TripMapper.java`
- `web-backend/src/main/java/com/teum/mapper/UserMapper.java`
- `web-backend/src/main/java/com/teum/repository/PlaceRepository.java`
- `web-backend/src/main/java/com/teum/repository/mybatis/MyBatisPlaceRepository.java`
- `web-backend/src/main/java/com/teum/repository/mybatis/MyBatisPreferenceRepository.java`
- `web-backend/src/main/java/com/teum/repository/mybatis/MyBatisResetTokenRepository.java`
- `web-backend/src/main/java/com/teum/repository/mybatis/MyBatisTripRepository.java`
- `web-backend/src/main/java/com/teum/repository/mybatis/MyBatisUserRepository.java`
- `web-backend/src/main/java/com/teum/spring/config/SpringConfig.java`
- `web-backend/src/main/java/com/teum/spring/config/WebAppInitializer.java`
- `web-backend/src/main/java/com/teum/spring/controller/ApiErrorHandler.java`
- `web-backend/src/main/java/com/teum/spring/controller/ApiSupport.java`
- `web-backend/src/main/java/com/teum/spring/controller/AuthController.java`
- `web-backend/src/main/java/com/teum/spring/controller/PageController.java`
- `web-backend/src/main/java/com/teum/spring/controller/PlaceController.java`
- `web-backend/src/main/java/com/teum/spring/controller/RuntimeController.java`
- `web-backend/src/main/java/com/teum/spring/controller/TripController.java`
- `web-backend/src/main/java/com/teum/spring/controller/UserController.java`
- `web-backend/src/main/java/com/teum/spring/service/AccountService.java`
- `web-backend/src/main/java/com/teum/spring/service/PasswordResetFacade.java`
- `web-backend/src/main/resources/mapper/PlaceMapper.xml`
- `web-backend/src/main/resources/mapper/PreferenceMapper.xml`
- `web-backend/src/main/resources/mapper/ResetTokenMapper.xml`
- `web-backend/src/main/resources/mapper/TripMapper.xml`
- `web-backend/src/main/resources/mapper/UserMapper.xml`
