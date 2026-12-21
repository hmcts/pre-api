# Pre-Recorded Evidence API (pre-api)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT) [![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=uk.gov.hmcts.reform%3Apre-api&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=uk.gov.hmcts.reform%3Apre-api) [![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=uk.gov.hmcts.reform%3Apre-api&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=uk.gov.hmcts.reform%3Apre-api) [![Vulnerabilities](https://sonarcloud.io/api/project_badges/measure?project=uk.gov.hmcts.reform%3Apre-api&metric=vulnerabilities)](https://sonarcloud.io/summary/new_code?id=uk.gov.hmcts.reform%3Apre-api) [![Coverage](https://sonarcloud.io/api/project_badges/measure?project=uk.gov.hmcts.reform%3Apre-api&metric=coverage)](https://sonarcloud.io/summary/new_code?id=uk.gov.hmcts.reform%3Apre-api)

## Table of Contents

* [Introduction](#introduction)
  * [Intro to Pre-Recorded Evidence](#intro-to-pre-recorded-evidence-system)
  * [Purpose of pre-api](#purpose-of-pre-api-in-the-system)
  * [Documentation](#documentation)
  * [PRE System Diagram](#pre-system-diagram-needs-to-be-updated)
  * [Other PRE Repositories](#other-pre-repositories)
  * [What's inside](#whats-inside)
  * [Plugins](#plugins)
* [Building, Deploying and Running the Application Locally](#building-deploying-and-running-the-application-locally)
  * [Prerequisites](#prerequisites)
  * [Building the application](#building-the-application)
  * [Running the database locally with Docker](#running-the-database-locally-with-docker)
* [Running the Tests Locally](#running-the-tests-locally)
  * [Running the Unit Tests](#running-the-unit-tests)
  * [Running the Integration Tests](#running-the-integration-tests)
  * [Running the Functional Tests](#running-the-functional-tests)
  * [Running the Smoke Tests](#running-the-smoke-tests)
* [Developing for the Pre-Recorded Evidence API](#developing-for-the-pre-recorded-evidence-api)
  * [Loading the Local Database with Test Data](#loading-the-local-database-with-test-data)
  * [Loading the Pull Request (PR) Database with Test Data (Defunct/Historical)](#loading-the-pull-request-pr-database-with-test-data-defuncthistorical)
  * [Connecting to your Pull Request (PR) Database](#connecting-to-your-pull-request-pr-database)
  * [Run Code Checks and All Non-Functional Tests](#run-code-checks-and-all-non-functional-tests)
  * [How to generate a Power Platform Custom Connector](#how-to-generate-a-power-platform-custom-connector)
  * [Running the Crons](#running-the-crons)
* [Troubleshooting](#troubleshooting)
  * [Common Issues](#common-issues)
* [License](#license)

## Introduction

### Intro to Pre-Recorded Evidence System

The Pre-Recorded Evidence (PRE) system is a service from HM Courts and Tribunal Service.

It allows the capturing of a video-recorded hearing or testimony. Recordings can be securely shared to advocates, or played back in court. You can learn more about the service
[here](https://tools.hmcts.net/confluence/display/S28/Pre-Recorded+Evidence).

If you can access Gov Slack, you can find us [on our Slack channel](https://moj.enterprise.slack.com/archives/C08M18G0KHV). Otherwise, please fill this contact form https://www.gov.uk/contact/govuk and ask for the issue to be referred to the Pre-Recorded Evidence technical team.

### Purpose of pre-api in the System

This code repository contains the source code for the Pre-Recorded Evidence API (pre-api).

pre-api is a Java Spring Boot application that serves as a backend API for both the PRE PowerApps app and the PRE Portal.

### Documentation

The API hosts numerous endpoints, which are [documented in Swagger](https://hmcts.github.io/cnp-api-docs/swagger.html?url=https://hmcts.github.io/cnp-api-docs/specs/pre-api.json#/).
If running PRE API locally, you can access the Swagger UI at [http://localhost:4550/swagger-ui/index.html](http://localhost:4550/swagger-ui/index.html).

### PRE System Diagram (Needs to be updated)

This diagram gives an overview of the PRE system which the pre-api connects to in its current state (not yet live)
```mermaid
    C4Context
      title System Context diagram for Pre-Recorded Evidence

      Person(adminUser, "Admin User", "")
      Person(judicialUser, "Judicial User", "")
      Person(professionalUser, "Professional User", "")


      System_Boundary(PowerPlatform, "Power Platform") {
        System(PowerApps, "Power Apps Forms", "User Authentication via MS Teams")
        System(PowerFlows, "Power Flows", "")
        SystemDb(Dataverse, "Dataverse", "")
      }

      Enterprise_Boundary(a0, "SDS Azure Tenant",) {
        System(Portal, "Portal", "User Authentication via Azure B2C")

        System_Boundary(api, "API") {
            System(api, "pre-api", "System Authentication via Azure APIm.<br/>User Authorisation via X-User-Id header")
            SystemDb(db, "API db")
        }

        System_Boundary(media, "Media") {
            SystemDb(blob, "Azure Blob Storage")
        }

      }

      Enterprise_Boundary(a1, "Media Kinda Azure Tenant",) {
        System(mk, "Media Kind")
      }

      BiRel(judicialUser, Portal, "")
      BiRel(adminUser, Portal, "")
      BiRel(adminUser, PowerApps, "")
      BiRel(professionalUser, Portal, "")
      BiRel(PowerApps, PowerFlows, "")
      Rel(Portal, PowerFlows, "")
      Rel(Portal, api, "")
      BiRel(PowerFlows, Dataverse, "")
      Rel(PowerApps, api, "")
      BiRel(PowerFlows, api, "")
      Rel(api, db, "")

      Rel(Portal, mk, "")
      Rel(PowerApps, mk, "")
      Rel(PowerFlows, mk, "")
      Rel(api, mk, "")
      Rel(mk, blob, "")
      UpdateElementStyle(api,  $bgColor="green", $borderColor="black")
      UpdateElementStyle(PowerPlatform)
      UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

### Other PRE Repositories
 * [PRE Power Platform Frontend](https://github.com/hmcts/pre-power-platform)
 * [PRE Shared Infrastructure](https://github.com/hmcts/pre-shared-infrastructure)
 * [PRE Portal](https://github.com/hmcts/pre-portal)

### What's inside

The repository is a working application. It contains:
 * application code
 * common plugins and libraries
 * docker setup
 * automatically publishes API documentation to [hmcts/cnp-api-docs](https://github.com/hmcts/cnp-api-docs)
 * code quality tools already set up
 * MIT license and contribution information
 * Helm chart using [chart-java](https://github.com/hmcts/chart-java).

The application exposes health endpoint (http://localhost:4550/health).

## Plugins

The repository contains the following plugins:

  * checkstyle

    https://docs.gradle.org/current/userguide/checkstyle_plugin.html

    Performs code style checks on Java source files using Checkstyle and generates reports from these checks.
    The checks are included in gradle's *check* task (you can run them by executing `./gradlew check` command).

  * pmd

    https://docs.gradle.org/current/userguide/pmd_plugin.html

    Performs static code analysis to finds common programming flaws. Included in gradle `check` task.


  * jacoco

    https://docs.gradle.org/current/userguide/jacoco_plugin.html

    Provides code coverage metrics for Java code via integration with JaCoCo.
    You can create the report by running the following command:

    ```bash
      ./gradlew jacocoTestReport
    ```
    The report will be created in build/reports subdirectory in your project directory.
  * io.spring.dependency-management
    https://github.com/spring-gradle-plugins/dependency-management-plugin
    Provides Maven-like dependency management. Allows you to declare dependency management
    using `dependency 'groupId:artifactId:version'`
    or `dependency group:'group', name:'name', version:version'`.
  * org.springframework.boot
    http://projects.spring.io/spring-boot/
    Reduces the amount of work needed to create a Spring application
  * org.owasp.dependencycheck
    https://jeremylong.github.io/DependencyCheck/dependency-check-gradle/index.html
    Provides monitoring of the project's dependent libraries and creating a report
    of known vulnerable components that are included in the build. To run it
    execute `gradle dependencyCheck` command.

  * com.github.ben-manes.versions

    https://github.com/ben-manes/gradle-versions-plugin

    Provides a task to determine which dependencies have updates. Usage:

    ```bash
      ./gradlew dependencyUpdates -Drevision=release
    ```

## Building, Deploying and Running the Application Locally

### Prerequisites

#### Setting Environment Variables

> **Note** ℹ️
> pre-api requires many environment variables to be set in order to run. You can get an idea of what they are by looking at the
> `.env.local` file in the root of the project.
---
To run the application locally, you need to set several environment variables. Follow these steps:

1. **Create a `.env` file.**
   In the root of the project, create a file named `.env`.
   > **Note** ℹ️
   > You could copy the `.env.local` file to `.env` with the command: `cp [.env.local](https://github.com/hmcts/pre-api/blob/master/.env.local) .env`

2. **Get the variable values.**
   Ask one of the [PRE developers](https://github.com/orgs/hmcts/teams/pre-rec-evidence) for the required environment variable values and add them to your `.env` file.

3. **Load the variables.**
   Run the following command in your terminal to load the variables from your `.env` file into your current shell session:

   ```bash
   export $(grep -v '^#' .env | xargs -0)
   ```

> **Note** ℹ️
> This command loads all the environment variables defined in your `.env` file (ignoring any lines that start with `#`, which are comments)
and exports them into your current session. This makes the variables available to the application when you run it.
Without the command, the application won't have the values it needs to function correctly.

### Building the application

> **Note** ℹ️
> The project uses [Gradle](https://gradle.org) as a build tool. It already contains
`./gradlew` wrapper script, so there's no need to install gradle.

To build the project execute the following command:

```bash
  ./gradlew build
```

### Running the database locally with Docker

1. **Build the Docker image for database:**

   ```bash
   docker-compose build
   ```

    This command will build the Docker image for the database using the `docker-compose.yml` in the root of the project.

2. **Start the database the application needs:**

   ```bash
   docker-compose up --detach
   ```

   This will start the database container (in the background, hence the --detach). As well as the adminer container
which is a web interface for managing the database and can be used or ignored.

### Start the application

Once the database is up and running you can start the application.

3. **Start the application with Gradle:**

   ```bash
   ./gradlew bootRun
   ```

   This will start the application directly from the source code (no need for JAR or image). Gradle may show the task as
83% EXECUTING—this is normal and just means the application is running and waiting for you to stop it.

   **Or Start the application with IntelliJ:**
    > **Note** ℹ️
    > Ask one of the [PRE developers](https://github.com/orgs/hmcts/teams/pre-rec-evidence) for
    > a `.env` file to put at the route of your project

    Intellij will not have the environment variables in its context so you will need to set them up in the run configuration.

    - Right click on the `Application` class (the one with the `@SpringBootApplication` annotation) and hover over "More Run/Debug"
    - Select "Modify Run Configuration"
    - In the "Run/Debug Configurations" window, select more options and make sure the "Environment Variables" field is ticked.
    - Click on the little folder next to the "Environment Variables" field
    - Navigate to your `.env` file and select it.

    Now you can run the application from IntelliJ:
    Right click the Application class (the one with the `@SpringBootApplication` annotation) and select "Run 'Application'".
    This will start the application in IntelliJ.

   **Or Start the application with JAR:**
   ```bash
   ./gradlew bootJar
   ```

   This will create a JAR file in the `build/libs` directory. You can run it with:

   ```bash
   java -jar build/libs/pre-api.jar
   ```

   **Or Start the application with a debugger:**
    To run with a debugger attached, you can run natively in an IDE, or attach:

    ```bash
    ./gradlew clean build bootRun --debug-jvm
    ```

    Let it run until it hangs with a listening message. Then in IntelliJ, select the Java process from Run > Attach to Process.

4. **No matter which method chosen to start up the application, check if the application is running:**

   Call the health endpoint:

   ```bash
   curl http://localhost:4550/health
   ```

   You should see a response similar to:

   ```
   {"status":"UP","diskSpace":{"status":"UP","total":249644974080,"free":137188298752,"threshold":10485760}}
   ```
    This indicates that the application is running healthily.

## Running the Tests Locally

### Running the Unit Tests

#### With the Command Line

To run the unit tests with the command line, execute the following command:

```bash
  ./gradlew test
```

This will run all the unit tests in the project and generate a report in `build/reports/tests/test/index.html`.
You can open this file in your browser to see the test results.

#### With IntelliJ

Right-click on the `src/test` directory in IntelliJ and select "Run 'Tests in 'pre-api.test'". This will run all the unit tests in the project.
You can also run individual test classes or methods by right-clicking on them and selecting "Run".

### Running the Integration Tests

To run integration tests, a docker image is needed for the postgres database (temp database for testing).
This will be set by ContainerImageNameSubstitutor during the running of the tests.

#### Pre-requisites
Testcontainers (test helper library) needs a postgres image for the test database it sets up. The image used is set
in ContainerImageNameSubstitutor. If a registry is not set, it pulls the image from Docker Hub.

To pull an image from the HMCTS Azure Container Registry (ACR) instead, you must login to the ACR first:

```bash
az login # if not logged in already

## (Select DCD-CNP-Prod subscription)

az acr login --name hmctsprod

docker image pull hmctsprod.azurecr.io/imported/postgres:16-alpine
```

#### With the Command Line
To run the integration tests with the command line, execute the following command:

```bash
  ./gradlew integration
```

This will run all the integration tests in the project and generate a report in `build/reports/tests/integration/index.html`.

#### With IntelliJ

Right-click on the `src/integrationTest` directory in IntelliJ and select "Run 'Tests in pre-api.IntegrationTest'". This will run all the integration tests in the project.

### Running the Functional Tests

#### Prerequisites

To run the functional tests, you need to have the application running locally. Follow the steps in the
[Building, Deploying and Running the Application Locally](#building-deploying-and-running-the-application-locally) section to start the application.

The functional tests need access to these four environment variables:

MEDIA_KIND_SUBSCRIPTION
MEDIA_KIND_TOKEN
GOV_NOTIFY_API_KEY=
GOV_NOTIFY_API_KEY_TEST

How to provide them to the tests will depend on which method you are using to run the tests. Detailed below:

#### With the Command Line

Export the variables above or alternatively set up all environment variables (including the four above) by following the
[Setting Environment Variables](#setting-environment-variables) section.

To run the functional tests, execute the following command:

```bash
  ./gradlew functional
```
#### With IntelliJ

Make sure your run configuration includes the necessary environment variables in the run configurations.
You can do this by right clicking the functionalTest folder, selecting `More Run/Debug` and then selecting "Edit Configurations".
In the run configuration window, select the "Environment Variables" field and add the required variables.

Right-click on the `src/functionalTest` directory in IntelliJ and select "Run 'Tests in pre-api.functionalTest'". This will run all the
functional tests in the project.

The test results will be displayed in the IntelliJ console. You can also view the test reports in the `build/reports/tests/functional/index.html` file.

### Running the Smoke Tests

#### With the Command Line

The smoke tests run the command:
```bash
  ./gradlew smoke
```

This will run all the smoke tests in the project and generate a report in `build/reports/tests/smoke/index.html`.

#### With IntelliJ

Right-click on the `src/smokeTest` directory in IntelliJ and select "Run 'Tests in pre-api.smokeTest'".
This will run all the smoke tests in the project.

## Developing for the Pre-Recorded Evidence API

You will need to have your laptop ready for DTS development. This includes:
- Setting up your laptop with DTS basics, see the Confluence page here
  [Mac Developers](https://tools.hmcts.net/confluence/display/DATS/EUC+Advice+for+%28NonAdmin%29Macbook+Developers)
- You will need SSH key in GitHub that is authorised for SSO access to HMCTS repos. See the
  [GitHub Docs: Authorizing an SSH key for use with SAML single sign-on](https://docs.github.com/en/authentication/connecting-to-github-with-ssh/authorizing-an-ssh-key-for-use-with-saml-single-sign-on)
  for more information.
- You will need to be a contributor to PRE or get help from one of the PRE developers(https://github.com/orgs/hmcts/teams/pre-rec-evidence)

### Loading the Local Database with Test Data

To load schemas and test data into your local postgresql database:

1. **Start the database container**
   ```bash
   docker-compose up --detach
   ```

2. **Run the data load script**
   ```bash
   bash docker/database/local/load_data_into_local_db.sh
   ```
   > **Note** ℹ️
   > You may need to make the script executable first with `chmod +x ./docker/database/local/load_data_into_local_db.sh`

This will:
- Apply all SQL migration scripts to the `pre-api-db` database container.
- Clean up temporary files.

Your local database will now be ready for you to play around with.

If it all goes wrong, simply clean up Docker and start again:

```bash
docker-compose rm
```

This clears stopped containers correctly.

### Loading the Pull Request (PR) Database with Test Data (Defunct/Historical)

> ⚠️ **TODO (PRE-5267):** This method is defunct and is to be rewritten to target ASO managed PR databases (or removed if no longer needed).

PR database pods are spun up at the same time as the application pod and so are empty when they start.
To load it with test data you can use the [`load_data_into_pr_db.sh`](docker/database/local/load_data_into_pr_db.sh)
script.

The script makes use of the same SQL migration files as the local database load script, but it applies them to the PR
database instead.

#### Prerequisites

- You will need to have the following installed, you can do this with Homebrew:
  - Azure cli: brew install azure-cli
  - kubectl: brew install kubectl
  - kubelogin: brew install Azure/kubelogin/kubelogin


If you see `bash: line 5: POSTGRES_PASSWORD: unbound variable`, it means it can't find the password:
1. Find the default postgres password from hmcts/chart-java
   https://github.com/hmcts/chart-java/blob/master/java/values.yaml#L61
2. Replace this line `export PGPASSWORD="\$POSTGRES_PASSWORD"` with `export PGPASSWORD="[password from chart-java]"`

#### Running the script

- Change directory to the script location:

```bash
cd docker/database/local
```

- Run the script with the PR number as an argument:

```bash
bash load_data_into_pr_db.sh [PR_NUMBER e.g. pr-1234]
```


#### Helpful notes

You can inspect the data to be loaded into the PR database by unzipping the tar file:

```bash
tar -xzf local_db_data.tar.gz
```

You can check the data has been loaded correctly by going to the PR URL and using the Swagger UI endpoints:
`https://pre-api-[PR_NUMBER e.g. pr-1234].dev.platform.hmcts.net/swagger-ui/index.html?urls.primaryName=pre-api`
(with F5 VPN on)


Grab an X-User-Id to use (will only be usable if the script has been run) by unzipping the tar file (mentioned above) and looking in:
docker/database/local/data/03_users/0314_app_access_202601091542.sql

### Connecting to your Pull Request (PR) Database

- PR databases are Azure Service Operator (ASO) managed (previously they were Bitnami PostgreSQL pods).
- Connection values (excluding credentials) are in `charts/pre-api/values.dev.template.yaml`.
- For credentials/access, contact a PRE developer.
- You can connect to the PR database using a database client (e.g. DBeaver, pgAdmin etc.)

### Run Code Checks and All Non-Functional Tests

To run code style/quality checks and all non-functional tests, execute the following command:

```bash
  ./gradlew check
```

### How to generate a Power Platform Custom Connector
Copy the [Swagger v2 spec](https://raw.githubusercontent.com/hmcts/pre-api/master/pre-api-stg.yaml) and paste it into
the [Power Platform Custom Connector](https://make.powerautomate.com/environments/3df85815-859a-e884-8b20-6a6dac1054a1/connections/custom) edit page. There will need to be a connector for prod and staging. The swagger spec is automatically updated in each PR.


### Running the Crons

You can manually run a cron task from the cli:

1. You will need to make sure your environment variables are set up. You can do this by following the instruction in the
[Setting Environment Variables](#setting-environment-variables) section.
2. The database must be running (as it needs the cron user info stored there). You can do this by following the instruction in the
   [Running the database locally with Docker](#running-the-database-locally-with-docker) section.
3. Run the task you are interested in by JAR:
```bash
  ./gradlew bootJar
```
TASK_NAME=[task] java -jar build/libs/pre-api.jar run
E.g.
TASK_NAME=CleanupLiveEvents java -jar build/libs/pre-api.jar run

or by source code:
```
TASK_NAME=CheckForMissingRecordings ./gradlew bootRun
```

### Perform edit requests

`PerformEditRequest` processes one pending edit request per run.

By default, it only picks up regular edit requests and skips force re-encode requests. Set
`PERFORM_EDIT_REQUEST_REENCODE_ONLY=true` to switch the same task to only pick up force re-encode requests.

```bash
TASK_NAME=PerformEditRequest ./gradlew bootRun
```

```bash
PERFORM_EDIT_REQUEST_REENCODE_ONLY=true \
TASK_NAME=PerformEditRequest \
./gradlew bootRun
```

### Re-encode recordings from CSV

`ReEncodeRecordingsFromCsv` creates force re-encode edit requests for recordings listed in a CSV file. It sets
`force_reencode` to `true` and `send_notifications` to `false` on every edit request it creates.

By default, the task will not create another re-encode request for a recording that already has a force re-encode edit
request. Set `REENCODE_RECORDINGS_FORCE=true` to override that check and submit a new re-encode request anyway.
Duplicate recording ids within the same CSV run are skipped.

The CSV requires `source_recording_id` and can include an optional `case_reference` column for clearer progress logs:

```csv
source_recording_id,case_reference
11111111-1111-1111-1111-111111111111,CASE-123
22222222-2222-2222-2222-222222222222,CASE-456
```

For deployments that build the CSV into the application, replace `src/main/resources/re-encode-recordings.csv` before
building the image and set `REENCODE_RECORDINGS_CSV_PATH=classpath:re-encode-recordings.csv`.

Run it by source:

```bash
REENCODE_RECORDINGS_CSV_PATH=classpath:re-encode-recordings.csv \
TASK_NAME=ReEncodeRecordingsFromCsv \
./gradlew bootRun
```

Or by JAR:

```bash
./gradlew bootJar
REENCODE_RECORDINGS_CSV_PATH=classpath:re-encode-recordings.csv \
TASK_NAME=ReEncodeRecordingsFromCsv \
java -jar build/libs/pre-api.jar run
```

Filesystem paths are also supported for local runs, for example
`REENCODE_RECORDINGS_CSV_PATH=/path/to/re-encode-recordings.csv`.

## Troubleshooting

### Common Issues

#### Application Fails to Start after Gradle BootRun
If the application fails to start after running `./gradlew bootRun`, check the following:


TASK_NAME=[task] java -jar pre-api.jar run

- **Check your environment variables:**
  Ensure all required variables are set and have the correct values.

- **How to set them:**
  Refer to the [Setting Environment Variables](#setting-environment-variables) section for detailed instructions on how to configure your environment.

- **Tip:**
  If you are using IntelliJ, make sure your run configuration includes the necessary environment variables in the run
configurations. If running from the terminal, confirm you have loaded your `.env` file as described.

#### Cloning or Pushing Issues (Git)

## Migration Tasks

This can be run in the same way as cron jobs.For example:

```bash
MIGRATION_DEBUG=true MIGRATION_TYPE=SECOND TASK_NAME=FetchData ./gradlew bootRun
```

## License
If you encounter authentication errors when cloning or pushing to the repository,
it may be due to your SSH key not being configured for GitHub SSO.

- **Check your SSH key:**
  Ensure your SSH key is added to your GitHub account.

- **Enable SSO for your SSH key:**
  HMCTS uses SSO SAML, you must authorize your SSH key for SSO access.
  Go to [GitHub SSH keys settings](https://github.com/settings/keys), find your key, and click **"Configure SSO"**
dropdown and authorise for HMCTS

- **More info:**
  See [GitHub Docs: Authorizing an SSH key for use with SAML single sign-on](https://docs.github.com/en/authentication/connecting-to-github-with-ssh/authorizing-an-ssh-key-for-use-with-saml-single-sign-on).

Once SSO is enabled for your SSH key, retry your Git operations.


## Monitoring and Logging

We use Azure Application Insights for storing our logs. Ask a teammate for the specific Azure resource to access them. Locally, we use Log4j.

This service is also monitored in production and staging environments by Dynatrace. Ask a team member for the URL of our specific Dynatrace instance.

### Application Insights

Application Insights is configured via the `lib/applicationinsights.json` file. The Dockerfile is configured to copy this file and download the App Insights client.

At runtime, the client is attached as a Java agent, enabling it to send logs to App Insights.

A connection string is used to connect to App Insights. This is configured to read from the Key Vault Secret mounted inside the pod.

Connecting to App Insights locally is possible, although a bit fiddly. The easiest way is to get the connection string from Azure, set it as an environment variable (`APPLICATIONINSIGHTS_CONNECTION_STRING`), and add the Java agent as a VM argument. You'll also need to remove or comment out the connection string line in the config file.

### Fortify

PRE API has been set up with Fortify at https://emea.fortify.com/Applications/43364

It is not yet possible to run Fortify scans remotely against PR branches, but they can be run locally through an IntelliJ plugin.

1. See [user guide](https://www.microfocus.com/documentation/fortify-on-demand/intj-254/)

2. Download: https://emea.fortify.com/Tools/Downloads

3. Restart IntelliJ

4. Tools > OpenText Core Application Security > Start Scan > Static

5. When you get to the auth page, select Identity Provider:
  * Base URL: https://api.emea.fortify.com
  * SSO Login URL: See PRE devs channel wiki on Slack

6. Results will be uploaded to [Fortify PRE API](https://emea.fortify.com/Applications/43364)


## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details
