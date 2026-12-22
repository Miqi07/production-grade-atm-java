# Contributing

## Development setup

Requirements:

- Java 17 or newer
- Maven 3.8 or newer

```bash
git clone https://github.com/Miqi07/production-grade-atm-java.git
cd production-grade-atm-java
mvn clean compile
```

## Validation

Run the test suite before submitting a pull request:

```bash
mkdir -p target/test-classes
javac -d target/test-classes $(find src/test/java src/main/java -name "*.java")
java -cp target/test-classes com.atm.AtmServiceTest
mvn -B clean compile
```

## Pull requests

- Keep changes focused and describe behavior changes clearly.
- Add or update tests for transaction, authentication, persistence, or validation changes.
- Do not commit `.data/`, generated class files, credentials, real card numbers, or PINs.
- Use descriptive commit messages.
