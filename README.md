# ACCART Checkout Service

The ACCART Checkout Service gives customers an itemized summary of a purchase before payment. It brings together the selected products, quantities, shipping address, and preferred payment method in a single checkout record.

## Run locally

1. If you don't have a `.env` file, copy `.env.example` to `.env` and replace both example passwords.
2. Start MySQL with `docker compose up -d --wait checkout-mysql`. If you already use a separate MySQL server, set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `.env` for that server and skip the Docker command.
3. From the project root, run `CheckoutServiceApplication` in IntelliJ or use `./mvnw spring-boot:run` (`.\mvnw.cmd spring-boot:run` on Windows). Check [service health](http://127.0.0.1:18082/actuator/health) for `UP`.

[Local configuration](config/application.properties) reads `.env` as Java properties, so use unquoted values. IntelliJ and Maven use `LOCAL_SERVER_PORT` (default `18082`). Docker Compose uses `SERVER_PORT` (default `8082`).

## Pricing and checkout history

The service checks the selected products and currency against its local catalog. It calculates each line total using the catalog price and requested quantity, then adds a single flat shipping fee to the subtotal.

Each checkout preserves the product names, prices, and shipping details as they were at the time of checkout. Later catalog changes leave the original totals intact. Customers can review their checkout history and cancel any checkout that is still **pending**.

## Current scope

The service records the customer's preferred payment method without collecting payment or placing an order. Checkout access is currently limited to local development, where the service accepts a user ID supplied by the client without verifying the customer's identity.
