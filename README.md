# spring-booter

[![CircleCI](https://circleci.com/gh/mn-io/spring-booter.svg?style=svg)](https://circleci.com/gh/mn-io/spring-booter)

This repository provides a Spring Boot setup with demo user account handling, 
including DB versioning and test coverage for units, e2e and concurrency. 

## Get started

__NB__: Inside `makefile` we define most relevant commands, e.g. how to start the application and request endpoints.
But they also described later here. 


### Setup

This project relies on MariaDB. 
For example, a simple instance can be started using vagrant and this setup at https://github.com/steveswinsburg/mariadb-vagrant.

In case of database problems, please check the spring log output as it writes where it tries to connect to.
By default it needs two databases:

- springbooter: app run, parameters in `pom.xml` (`dev` profile as default) 
- springbooter_test: e2e tests, parameters in `application-test.yml`

__NB__: Before the first app run (not tests), please run `make db-update` to create table structure.
DB migration is __not__ done automatically at start up as any DB modification, maybe for production, shall happen intentionally.


### Run

Execute `make mvn-run` to start the application.


### Play

The application output is intend to be expressive and mostly self explaining. Please take a few minutes for reading it.
We are providing SwaggerUI, therefore open http://localhost:8080/swagger-ui.html to explore all endpoints.

Some endpoints are mapped within `makefile` - feel free to run them. For a basic understanding what use cases are covered 
take a look at the integration tests in [UserUseCaseIntegrationTest.java](https://github.com/mn-io/spring-booter/blob/main/src/test/java/net/mnio/springbooter/controller/UserUseCaseIntegrationTest.java).

IntelliJ works well with Spring and Spring Actuator, therefore you can check out the 'Run Dashbord'.



### Permissions

| Annotation at endpoint | Available for                              |
| ---------------------- | ------------------------------------------ |
| none                   | logged in users                            |
| `@PermitPublic`        | everyone                                   |
| `@PermitAdmin`         | users with `admin` set in table `user`     |
| not a controller       | same as `@PermitAdmin`, e.g. actuator      |

There is no endpoint to make somebody an admin, run `UPDATE user SET admin = TRUE WHERE email = '...'`. In development Alice is an admin.


## Testing

As a demo project we are going to demonstrate how different tests can be written. 

Run `make docker-test` to execute all tests in docker, including the database. No local JDK or MariaDB is needed.

In general test coverage is quite high. (Sorry, but I was too lazy to setup SureFire with SonarCube, etc.)

| Element       | Class %     | Method %     | Line %       |
| ------------- | ----------- | ------------ | ------------ |
| bootstrap     | 80% (8/10)  | 75% (15/20)  | 77% (80/103) |
| controller    | 83% (15/18) | 84% (39/46)  | 79% (99/125) |
| persistence   | 100% (3/3)  | 75% (15/20)  | 64% (27/42)  |
| services      | 100% (3/3)  | 87% (7/8)    | 93% (30/32)  |
| util          | 100% (4/4)  | 100% (10/10) | 100% (32/32) |
| Application   | 100% (1/1)  | 0% (0/1)     | 20% (1/5)    |


Tests can be seen in different ways, ignoring UI tests as we have a (micro)service oriented backend.


1. Unit tests: They take up the most space as they test happy paths 
  (what is indented to happen) and edge cases (kind of fuzzy testing for weird parameters).

2. Integration or E2E tests: They run against a real, but still non production, environment (e.g. including database) 
   and check whether the orchestration of different components work as desired. For example to check if an email 
   address is unique - it does not matter if this constraint is ensured by a service, transaction, db constraint 
   or whatsoever. An interesting discussion about the terms can be found here: https://martinfowler.com/bliki/IntegrationTest.html
  
   
Practical speaking it can be hard to place tests in the correct box. In this project we are covering some of the test case several times.
As test writing should be fast and convenient (TDD, Clean Code!), this should not be a pain. 


When tests start to fail it can be easily tracked down what went wrong by analysing what started to fail logical first. 
Another advantage of double coverage on different test level is that we 
can be sure that code behaves correctly all the time, even if for instance a mock component is replaced by a 
working one by accident and we commited the code. 


### Concurrency

One thing is usually not considered while testing. How does our code behaves on race conditions? 
As a matter of fact most Spring endpoint calls run in a single thread and is designed to be stateless. But in the end we need to
save our data in the single point of truth, which is our database. But how can we sure that an exception triggers a rollback or 
a rollback cleans up everything within a transaction?

Therefore [jConcurrencyOrchestra](https://github.com/mn-io/jConcurrencyOrchestra) was created and is used here.


A implementation can be seen in [UserControllerConcurrencyTest.java](https://github.com/mn-io/spring-booter/blob/main/src/test/java/net/mnio/springbooter/controller/UserControllerConcurrencyTest.java).
This code in combination with the test library documentation should be self explaining. 


__Test case__: How does the system behaves if the same user is updated at the same time?
It can either overwrite the first change (last write wins), throw an exception (first write wins) or maybe even corrupt the data.
What will happen?


#### Where to interrupt

We interrupt just before a user is saved. Production code does not know about it:
[AbstractConcurrencyTest.java](https://github.com/mn-io/spring-booter/blob/main/src/test/java/net/mnio/springbooter/AbstractConcurrencyTest.java)
wraps `UserRepository.save()` and calls the `OrchestratedInterruptServiceImpl` first.


#### How to create tasks and orchestrate running order

<pre>
finish(signUp)                  o creates the user
                                x
until(update1, BEFORE_SAVE)     o loads the user
                                . waiting...
finish(update2)                 . o loads and saves the user
                                . x
finish(update1)                 | tries to save an outdated user
                                x finishes with http status 409
</pre>

The first write wins, the second one gets an `ObjectOptimisticLockingFailureException`.
The same way we test that a user, who is deleted during an update, is not created again.


## FAQ
 
 Why not using spring security:
 - overall complex with servlets, auto configuration, adds several filters (count: 12)
 - it feels like to have unknown code/endpoints/configuration is more error prone instead of adding simple code myself
 - Configuration is way to complex: https://docs.spring.io/spring-security/site/docs/current/reference/html/jc.html
 - CSRF is simple to implement if authentication is used
 - Spring violates the simple REST API paradigm.
 
 ... but do not do crypto yourself!
- of course not: this project is using Apache Shiro
