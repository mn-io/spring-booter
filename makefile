# NB; install maven first

# Create diff.sql from java code
# steps:
#  1.) Create hibernate entities and run command below
#  2.) Review changes and append them to `00-master.sql`
#  3.) Run db-update command from makefile to apply changes

db-create-diff:
	mvn -e -X clean compile liquibase:diff

# Applies master.sql to database
db-update:
	mvn liquibase:update

mvn-tree:
	mvn dependency:tree -Dverbose

mvn-run:
	mvn spring-boot:run

# Runs all tests in docker, neither a local JDK nor a database is needed
DOCKER_TEST = docker compose -f docker-compose.test.yml

docker-test:
	@trap '$(DOCKER_TEST) down' EXIT; $(DOCKER_TEST) run --rm tests


# NB: install curl and jq

HOST = http://localhost:8080

# expires after 24 hours, then use api-session-login and add SESSION_TOKEN=... to your command
SESSION_TOKEN = "alice-session-token"

HEADER_SESSION = "X-Session-Token: ${SESSION_TOKEN}"
HEADER_JSON = "Content-Type: application/json"

api-hello-world:
	curl -s ${HOST}/hello/world | jq

api-users-list:
	curl -s -H ${HEADER_SESSION} ${HOST}/users | jq

api-user-signup:
	curl -s -d '{"email":"bob@gmail.com", "name":"Bob", "password": "bob"}' -H ${HEADER_JSON} -X POST ${HOST}/users | jq

api-user-delete:
	curl -s -i -H ${HEADER_SESSION} -X DELETE ${HOST}/users

api-session-login:
	@RESPONSE=`curl -s -i -d '{"email":"alice@alice.com", "password": "alice"}' -H ${HEADER_JSON} -X POST ${HOST}/session`; \
	echo "$$RESPONSE" | grep "X-Session-Token:"; \
	echo "$$RESPONSE" | tail -n1 | jq

api-session-logout:
	curl -s -i -H ${HEADER_SESSION} -X DELETE ${HOST}/session
