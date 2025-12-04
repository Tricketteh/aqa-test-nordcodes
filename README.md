# AQA: тесты для internal-0.0.1-SNAPSHOT.jar

Кратко: Здесь находятся автотесты для задания.
Покрыто: LOGIN, ACTION, LOGOUT, невалидные токены, проверка X-Api-Key.

## Требования
- Java 17+
- Maven 3.8+
- `internal-0.0.1-SNAPSHOT.jar` - скачайте и положите в корень репозитория (рядом с pom.xml).

## Ссылка на тестируемое приложение (из задания)
- Ссылка: `https://gametests.nyc.wf/aqa.7z`
- Пароль архива: `g7%Kp9#rX2bL`
- Для запуска локально (если хотите сами поднимать):
```bash
java -jar -Dsecret=qazWSXedc -Dmock=http://localhost:8888/ internal-0.0.1-SNAPSHOT.jar
