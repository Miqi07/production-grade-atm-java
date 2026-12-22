# Production-Grade ATM

A secure, persistent, command-line ATM application written in Java. It demonstrates account management, card authentication, transaction auditing, and failure-safe file persistence.

> This is an educational implementation and not a payment-network or banking-system integration.

## Features

- PBKDF2-SHA256 PIN hashing with per-card salt
- Three-attempt card blocking
- Balance lookup
- Cash deposits
- Withdrawals with per-card daily limits
- Inter-account transfers
- ATM cash inventory checks
- Atomic CSV state writes
- Append-only transaction journal
- Session receipts
- Card insertion and eject lifecycle

## Demo data

| Card | PIN | Account | Initial balance |
|---|---|---|---|
| `111111111111` | `1234` | 1001 | $500.00 |
| `222222222222` | `4321` | 1002 | $300.00 |

## Requirements

- Java 17 or newer
- Maven 3.8 or newer

## Run

```bash
mvn compile
mvn exec:java
```

To keep data in a custom directory:

```bash
mvn exec:java -Dexec.args="./production-data"
```

## Test

```bash
mkdir -p target/test-classes
javac -d target/test-classes $(find src/test/java src/main/java -name "*.java")
java -cp target/test-classes com.atm.AtmServiceTest
```

## Data files

Runtime state is stored under `.data/` by default:

- `accounts.csv` - Account balances and withdrawal limits
- `cards.csv` - Card links and PBKDF2 PIN credentials
- `transactions.csv` - Append-only transaction ledger

Writes use temporary files and atomic replacement when supported by the operating system.

## Project structure

```text
src/main/java/com/atm/
├── MainProgram.java
├── model/
├── security/
├── service/
└── storage/
src/test/java/com/atm/
└── AtmServiceTest.java
```

## Security and production limitations

This project is designed for local/educational use. A real deployment should add:

- A production database with ACID transactions
- Hardware Security Module-backed PIN keys
- TLS/mTLS and mutual authentication
- Role-based access control
- Immutable remote audit storage
- Key rotation and secrets management
- Card scheme certification and EMV integration
- Formal reconciliation and settlement services
- Monitoring, alerting, and disaster recovery

## License

MIT
